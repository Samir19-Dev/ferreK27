package com.ferrek27.auth.service;

import com.ferrek27.auth.dto.LoginRequest;
import com.ferrek27.auth.dto.LoginResponse;
import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.exception.InvalidRefreshTokenException;
import com.ferrek27.exception.ResourceNotFoundException;
import com.ferrek27.exception.TooManyRequestsException;
import com.ferrek27.security.CustomUserDetailsService;
import com.ferrek27.security.JwtService;
import com.ferrek27.security.LoginRateLimiter;
import com.ferrek27.security.PasswordPolicy;
import com.ferrek27.security.SecurityUtils;
import com.ferrek27.user.dto.UsuarioDTO;
import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.mapper.UsuarioMapper;
import com.ferrek27.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_INTENTOS_CUENTA = 5;
    private static final int MINUTOS_BLOQUEO = 15;

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final AuditoriaService auditoriaService;
    private final LoginRateLimiter rateLimiter;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;

    public record LoginResult(LoginResponse response, String refreshToken) {
    }

    public LoginResult login(LoginRequest request, String ipCliente) {
        rateLimiter.verificarPermitido(ipCliente);

        Usuario usuario = usuarioRepository
                .findByUsuarioOrCorreo(request.getIdentificador(), request.getIdentificador())
                .orElse(null);

        if (usuario != null && usuario.getBloqueadoHasta() != null
                && usuario.getBloqueadoHasta().isAfter(LocalDateTime.now())) {
            throw new TooManyRequestsException("Cuenta bloqueada temporalmente. Intente mas tarde.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getIdentificador(), request.getContrasena()));
        } catch (AuthenticationException ex) {
            rateLimiter.registrarFallo(ipCliente);
            if (usuario != null) {
                registrarIntentoFallido(usuario);
            }
            auditoriaService.registrarParaUsuario(usuario, "LOGIN_FALLIDO", "Usuario",
                    usuario != null ? usuario.getId() : null,
                    "Intento fallido desde " + ipCliente);
            throw ex;
        }

        if (usuario == null) {
            throw new ResourceNotFoundException("Usuario no encontrado");
        }

        if ((usuario.getIntentosFallidos() != null && usuario.getIntentosFallidos() > 0)
                || usuario.getBloqueadoHasta() != null) {
            usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(null);
            usuarioRepository.save(usuario);
        }
        rateLimiter.limpiar(ipCliente);

        UserDetails userDetails = userDetailsService.loadUserByUsername(usuario.getUsuario());
        String accessToken = generarAccessToken(userDetails, usuario);
        String refreshToken = refreshTokenService.crear(usuario);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities()));
        auditoriaService.registrar("LOGIN", "Usuario", usuario.getId(), "Inicio de sesion");

        return new LoginResult(construirRespuesta(accessToken, usuario), refreshToken);
    }

    /**
     * Rota el refresh token y emite un nuevo access token corto. Si el token
     * presentado ya fue revocado se asume reuso y se revoca toda la familia.
     */
    public LoginResult refresh(String refreshTokenPlano) {
        RefreshTokenService.Rotado rotado = refreshTokenService.rotar(refreshTokenPlano)
                .orElseThrow(InvalidRefreshTokenException::new);
        Usuario usuario = rotado.usuario();
        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new InvalidRefreshTokenException();
        }
        String accessToken = generarAccessToken(userDetailsService.loadUserByUsername(usuario.getUsuario()), usuario);
        return new LoginResult(construirRespuesta(accessToken, usuario), rotado.tokenPlano());
    }

    public UsuarioDTO perfil(String username) {
        Usuario usuario = usuarioRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        return UsuarioMapper.toDTO(usuario);
    }

    /**
     * Cambia la contrasena del usuario autenticado. Exige la contrasena actual,
     * aplica la politica vigente y descarta las sesiones previas. Devuelve un
     * nuevo par de tokens para que la sesion continue sin volver a entrar.
     */
    @Transactional
    public LoginResult cambiarContrasena(String contrasenaActual, String contrasenaNueva) {
        Usuario usuario = SecurityUtils.currentUsername()
                .flatMap(usuarioRepository::findByUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        if (contrasenaActual == null || !passwordEncoder.matches(contrasenaActual, usuario.getContrasena())) {
            throw new BusinessException("La contrasena actual no es correcta");
        }
        PasswordPolicy.validar(contrasenaNueva);
        if (passwordEncoder.matches(contrasenaNueva, usuario.getContrasena())) {
            throw new BusinessException("La nueva contrasena debe ser diferente a la actual");
        }

        usuario.setContrasena(passwordEncoder.encode(contrasenaNueva));
        usuario.setDebeCambiarContrasena(false);
        int version = usuario.getTokenVersion() == null ? 0 : usuario.getTokenVersion();
        usuario.setTokenVersion(version + 1);
        usuarioRepository.save(usuario);
        refreshTokenService.revocarTodos(usuario.getId());
        auditoriaService.registrar("CAMBIO_CONTRASENA", "Usuario", usuario.getId(), "Cambio de contrasena");

        UserDetails userDetails = userDetailsService.loadUserByUsername(usuario.getUsuario());
        String accessToken = generarAccessToken(userDetails, usuario);
        String refreshToken = refreshTokenService.crear(usuario);
        return new LoginResult(construirRespuesta(accessToken, usuario), refreshToken);
    }

    @Transactional
    public void logout(String refreshTokenPlano) {
        refreshTokenService.revocarPorToken(refreshTokenPlano);
        SecurityUtils.currentUsername()
                .flatMap(usuarioRepository::findByUsuario)
                .ifPresent(usuario -> {
                    int version = usuario.getTokenVersion() == null ? 0 : usuario.getTokenVersion();
                    usuario.setTokenVersion(version + 1);
                    usuarioRepository.save(usuario);
                    refreshTokenService.revocarTodos(usuario.getId());
                    auditoriaService.registrar("LOGOUT", "Usuario", usuario.getId(), "Cierre de sesion");
                });
    }

    private String generarAccessToken(UserDetails userDetails, Usuario usuario) {
        int versionToken = usuario.getTokenVersion() == null ? 0 : usuario.getTokenVersion();
        return jwtService.generateToken(userDetails, usuario.getRol().name(), usuario.getNombre(), versionToken);
    }

    private LoginResponse construirRespuesta(String accessToken, Usuario usuario) {
        return LoginResponse.builder()
                .token(accessToken)
                .tipo("Bearer")
                .usuario(UsuarioMapper.toDTO(usuario))
                .build();
    }

    private void registrarIntentoFallido(Usuario usuario) {
        int intentos = (usuario.getIntentosFallidos() == null ? 0 : usuario.getIntentosFallidos()) + 1;
        if (intentos >= MAX_INTENTOS_CUENTA) {
            usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(MINUTOS_BLOQUEO));
        } else {
            usuario.setIntentosFallidos(intentos);
        }
        usuarioRepository.save(usuario);
    }
}
