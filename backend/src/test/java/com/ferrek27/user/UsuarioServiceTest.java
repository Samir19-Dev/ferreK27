package com.ferrek27.user;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.auth.service.RefreshTokenService;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.user.dto.UsuarioDTO;
import com.ferrek27.user.dto.UsuarioRequest;
import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.repository.UsuarioRepository;
import com.ferrek27.user.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditoriaService auditoriaService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private UsuarioService usuarioService;

    private UsuarioRequest request;

    @BeforeEach
    void setUp() {
        request = UsuarioRequest.builder()
                .nombre("Empleado Prueba")
                .correo("empleado@ferrek27.com")
                .usuario("empleado1")
                .contrasena("Secreta123*")
                .rol(Rol.EMPLEADO)
                .estado(true)
                .build();
    }

    @Test
    void creaUsuarioCifrandoLaContrasena() {
        when(usuarioRepository.existsByUsuario("empleado1")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("empleado@ferrek27.com")).thenReturn(false);
        when(passwordEncoder.encode("Secreta123*")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario u = invocation.getArgument(0);
            u.setId(10L);
            return u;
        });

        UsuarioDTO dto = usuarioService.crear(request);

        assertEquals(10L, dto.getId());
        assertEquals("empleado1", dto.getUsuario());
        assertEquals(Rol.EMPLEADO, dto.getRol());
        assertTrue(dto.getEstado());
        assertTrue(dto.getDebeCambiarContrasena());
        verify(passwordEncoder).encode("Secreta123*");
        verify(usuarioRepository).save(any(Usuario.class));
        verify(auditoriaService).registrar(eq("CREAR"), eq("Usuario"), eq(10L), anyString());
    }

    @Test
    void rechazaUsuarioDuplicado() {
        when(usuarioRepository.existsByUsuario("empleado1")).thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class, () -> usuarioService.crear(request));

        assertTrue(error.getMessage().contains("usuario"));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void exigeContrasenaAlCrear() {
        request.setContrasena(" ");
        when(usuarioRepository.existsByUsuario("empleado1")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("empleado@ferrek27.com")).thenReturn(false);

        assertThrows(BusinessException.class, () -> usuarioService.crear(request));
    }

    @Test
    void rechazaContrasenaDebil() {
        when(usuarioRepository.existsByUsuario("empleado1")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("empleado@ferrek27.com")).thenReturn(false);

        request.setContrasena("corta1*");
        BusinessException corta = assertThrows(BusinessException.class, () -> usuarioService.crear(request));
        assertTrue(corta.getMessage().contains("10"));

        request.setContrasena("sololetrasminusculas");
        BusinessException sinComplejidad = assertThrows(BusinessException.class, () -> usuarioService.crear(request));
        assertTrue(sinComplejidad.getMessage().contains("mayuscula"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }
}
