package com.ferrek27.inventario.mapper;

import com.ferrek27.inventario.dto.MovimientoDTO;
import com.ferrek27.inventario.entity.MovimientoInventario;

public final class MovimientoMapper {

    private MovimientoMapper() {
    }

    public static MovimientoDTO toDTO(MovimientoInventario m) {
        if (m == null) {
            return null;
        }
        return MovimientoDTO.builder()
                .id(m.getId())
                .productoId(m.getProducto() != null ? m.getProducto().getId() : null)
                .productoNombre(m.getProducto() != null ? m.getProducto().getNombre() : null)
                .productoCodigo(m.getProducto() != null ? m.getProducto().getCodigo() : null)
                .tipoMovimiento(m.getTipoMovimiento())
                .cantidadAnterior(m.getCantidadAnterior())
                .cantidadMovimiento(m.getCantidadMovimiento())
                .cantidadFinal(m.getCantidadFinal())
                .motivo(m.getMotivo())
                .usuario(m.getUsuario() != null ? m.getUsuario().getNombre() : null)
                .fechaMovimiento(m.getFechaMovimiento())
                .build();
    }
}
