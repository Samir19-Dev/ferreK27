package com.ferrek27.auditoria.service;

import com.ferrek27.auditoria.entity.Auditoria;
import com.ferrek27.auditoria.repository.AuditoriaRepository;
import com.ferrek27.security.SecurityUtils;
import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;
    private final UsuarioRepository usuarioRepository;

    public void registrar(String accion, String entidad, Object entidadId, String detalle) {
        Usuario usuario = SecurityUtils.currentUsername()
                .flatMap(usuarioRepository::findByUsuario)
                .orElse(null);
        guardar(usuario, accion, entidad, entidadId, detalle);
    }

    /**
     * Registra un evento asociado a un usuario explicito. Se usa durante el login,
     * donde todavia no existe un contexto de seguridad autenticado.
     */
    public void registrarParaUsuario(Usuario usuario, String accion, String entidad, Object entidadId, String detalle) {
        guardar(usuario, accion, entidad, entidadId, detalle);
    }

    private void guardar(Usuario usuario, String accion, String entidad, Object entidadId, String detalle) {
        auditoriaRepository.save(Auditoria.builder()
                .usuario(usuario)
                .accion(accion)
                .entidad(entidad)
                .entidadId(entidadId == null ? null : String.valueOf(entidadId))
                .detalle(detalle)
                .build());
    }
}
