package com.ferrek27.proveedor.mapper;

import com.ferrek27.proveedor.dto.ProveedorDTO;
import com.ferrek27.proveedor.entity.Proveedor;

public final class ProveedorMapper {

    private ProveedorMapper() {
    }

    public static ProveedorDTO toDTO(Proveedor p) {
        if (p == null) {
            return null;
        }
        return ProveedorDTO.builder()
                .id(p.getId())
                .nombre(p.getNombre())
                .nit(p.getNit())
                .telefono(p.getTelefono())
                .correo(p.getCorreo())
                .direccion(p.getDireccion())
                .estado(p.getEstado())
                .fechaCreacion(p.getFechaCreacion())
                .build();
    }
}
