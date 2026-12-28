package com.ferrek27.categoria.mapper;

import com.ferrek27.categoria.dto.CategoriaDTO;
import com.ferrek27.categoria.entity.Categoria;

public final class CategoriaMapper {

    private CategoriaMapper() {
    }

    public static CategoriaDTO toDTO(Categoria c) {
        if (c == null) {
            return null;
        }
        return CategoriaDTO.builder()
                .id(c.getId())
                .nombre(c.getNombre())
                .descripcion(c.getDescripcion())
                .estado(c.getEstado())
                .fechaCreacion(c.getFechaCreacion())
                .build();
    }
}
