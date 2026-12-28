package com.ferrek27.security;

import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        try {
            String username = jwtService.extractUsername(token);
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                Usuario usuario = usuarioRepository.findByUsuario(username).orElse(null);
                if (usuario == null
                        || !Boolean.TRUE.equals(usuario.getEstado())
                        || jwtService.extractTokenVersion(token) != versionDe(usuario)) {
                    noAutorizado(response, "Sesion invalida o expirada");
                    return;
                }

                UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                if (!userDetails.isEnabled() || !jwtService.isTokenValid(token, userDetails)) {
                    noAutorizado(response, "Token invalido o expirado");
                    return;
                }

                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);

                if (Boolean.TRUE.equals(usuario.getDebeCambiarContrasena())
                        && !rutaPermitidaConCambioPendiente(request)) {
                    prohibido(response, "Debe cambiar la contrasena inicial antes de continuar");
                    return;
                }
            }
        } catch (Exception ex) {
            noAutorizado(response, "Token invalido o expirado");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private int versionDe(Usuario usuario) {
        return usuario.getTokenVersion() == null ? 0 : usuario.getTokenVersion();
    }

    /**
     * Mientras la cuenta tenga un cambio de contrasena pendiente solo se
     * permite usar los endpoints de autenticacion (login, refresh, perfil,
     * logout y cambio de contrasena) y el healthcheck.
     */
    private boolean rutaPermitidaConCambioPendiente(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return path.equals("/api/auth")
                || path.startsWith("/api/auth/")
                || path.equals("/actuator/health");
    }

    private void noAutorizado(HttpServletResponse response, String mensaje) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"mensaje\":\"" + mensaje + "\"}");
    }

    private void prohibido(HttpServletResponse response, String mensaje) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"mensaje\":\"" + mensaje + "\"}");
    }
}
