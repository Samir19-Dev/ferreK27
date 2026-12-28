package com.ferrek27.user.mapper;

import com.ferrek27.user.dto.UsuarioDTO;
import com.ferrek27.user.entity.Usuario;

public final class UsuarioMapper {

    private UsuarioMapper() {
    }

    public static UsuarioDTO toDTO(Usuario u) {
        if (u == null) {
            return null;
        }
        return UsuarioDTO.builder()
                .id(u.getId())
                .nombre(u.getNombre())
                .documento(u.getDocumento())
                .telefono(u.getTelefono())
                .correo(u.getCorreo())
                .usuario(u.getUsuario())
                .rol(u.getRol())
                .estado(u.getEstado())
                .debeCambiarContrasena(Boolean.TRUE.equals(u.getDebeCambiarContrasena()))
                .fechaCreacion(u.getFechaCreacion())
                .build();
    }
}
