package com.ferrek27.user.service;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.auth.service.RefreshTokenService;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.exception.ResourceNotFoundException;
import com.ferrek27.security.PasswordPolicy;
import com.ferrek27.security.SecurityUtils;
import com.ferrek27.user.Rol;
import com.ferrek27.user.dto.UsuarioDTO;
import com.ferrek27.user.dto.UsuarioRequest;
import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.mapper.UsuarioMapper;
import com.ferrek27.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;
    private final RefreshTokenService refreshTokenService;

    public List<UsuarioDTO> listar() {
        return usuarioRepository.findAllByOrderByNombreAsc().stream().map(UsuarioMapper::toDTO).toList();
    }

    public List<UsuarioDTO> listarEmpleados() {
        return usuarioRepository.findByRolOrderByNombreAsc(Rol.EMPLEADO).stream().map(UsuarioMapper::toDTO).toList();
    }

    public UsuarioDTO obtener(Long id) {
        return UsuarioMapper.toDTO(buscar(id));
    }

    @Transactional
    public UsuarioDTO crear(UsuarioRequest request) {
        if (usuarioRepository.existsByUsuario(request.getUsuario())) {
            throw new BusinessException("Ya existe un usuario con ese nombre de usuario");
        }
        if (usuarioRepository.existsByCorreo(request.getCorreo())) {
            throw new BusinessException("Ya existe un usuario con ese correo");
        }
        if (request.getContrasena() == null || request.getContrasena().isBlank()) {
            throw new BusinessException("La contrasena es obligatoria para crear un usuario");
        }
        PasswordPolicy.validar(request.getContrasena());

        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre())
                .documento(request.getDocumento())
                .telefono(request.getTelefono())
                .correo(request.getCorreo())
                .usuario(request.getUsuario())
                .contrasena(passwordEncoder.encode(request.getContrasena()))
                .rol(request.getRol())
                .estado(request.getEstado() == null || request.getEstado())
                .tokenVersion(0)
                .debeCambiarContrasena(true)
                .build();

        usuarioRepository.save(usuario);
        auditoriaService.registrar("CREAR", "Usuario", usuario.getId(), "Usuario creado: " + usuario.getUsuario());
        return UsuarioMapper.toDTO(usuario);
    }

    @Transactional
    public UsuarioDTO actualizar(Long id, UsuarioRequest request) {
        Usuario usuario = buscar(id);
        Long idSesion = SecurityUtils.currentUsername()
                .flatMap(usuarioRepository::findByUsuario)
                .map(Usuario::getId)
                .orElse(null);
        boolean esPropioUsuario = idSesion != null && idSesion.equals(usuario.getId());

        boolean eraAdminActivo = usuario.getRol() == Rol.ADMIN && Boolean.TRUE.equals(usuario.getEstado());
        boolean seraAdminActivo = request.getRol() == Rol.ADMIN
                && (request.getEstado() == null ? Boolean.TRUE.equals(usuario.getEstado()) : request.getEstado());
        if (eraAdminActivo && !seraAdminActivo
                && usuarioRepository.countByRolAndEstadoTrue(Rol.ADMIN) <= 1) {
            throw new BusinessException("No se puede dejar el sistema sin administradores activos");
        }

        usuarioRepository.findByUsuario(request.getUsuario())
                .filter(u -> !u.getId().equals(id))
                .ifPresent(u -> {
                    throw new BusinessException("Ya existe un usuario con ese nombre de usuario");
                });
        usuarioRepository.findByCorreo(request.getCorreo())
                .filter(u -> !u.getId().equals(id))
                .ifPresent(u -> {
                    throw new BusinessException("Ya existe un usuario con ese correo");
                });

        usuario.setNombre(request.getNombre());
        usuario.setDocumento(request.getDocumento());
        usuario.setTelefono(request.getTelefono());
        usuario.setCorreo(request.getCorreo());
        usuario.setUsuario(request.getUsuario());
        usuario.setRol(request.getRol());
        boolean sesionesInvalidadas = false;
        if (request.getEstado() != null) {
            if (Boolean.TRUE.equals(usuario.getEstado()) && !request.getEstado()) {
                sesionesInvalidadas = true;
            }
            usuario.setEstado(request.getEstado());
        }
        if (request.getContrasena() != null && !request.getContrasena().isBlank()) {
            PasswordPolicy.validar(request.getContrasena());
            usuario.setContrasena(passwordEncoder.encode(request.getContrasena()));
            if (!esPropioUsuario) {
                usuario.setDebeCambiarContrasena(true);
            }
            incrementarVersionToken(usuario);
            sesionesInvalidadas = true;
        }
        if (sesionesInvalidadas) {
            refreshTokenService.revocarTodos(usuario.getId());
        }

        usuarioRepository.save(usuario);
        auditoriaService.registrar("ACTUALIZAR", "Usuario", usuario.getId(), "Usuario actualizado: " + usuario.getUsuario());
        return UsuarioMapper.toDTO(usuario);
    }

    @Transactional
    public UsuarioDTO cambiarEstado(Long id, boolean estado) {
        Usuario usuario = buscar(id);
        if (!estado && usuario.getRol() == Rol.ADMIN && Boolean.TRUE.equals(usuario.getEstado())
                && usuarioRepository.countByRolAndEstadoTrue(Rol.ADMIN) <= 1) {
            throw new BusinessException("No se puede dejar el sistema sin administradores activos");
        }
        usuario.setEstado(estado);
        if (!estado) {
            incrementarVersionToken(usuario);
            refreshTokenService.revocarTodos(usuario.getId());
        }
        usuarioRepository.save(usuario);
        auditoriaService.registrar(estado ? "ACTIVAR" : "DESACTIVAR", "Usuario", usuario.getId(),
                "Usuario " + usuario.getUsuario() + (estado ? " activado" : " desactivado"));
        return UsuarioMapper.toDTO(usuario);
    }

    private void incrementarVersionToken(Usuario usuario) {
        int version = usuario.getTokenVersion() == null ? 0 : usuario.getTokenVersion();
        usuario.setTokenVersion(version + 1);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id " + id));
    }
}
