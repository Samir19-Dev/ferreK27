package com.ferrek27.devolucion.mapper;

import com.ferrek27.devolucion.dto.DevolucionDTO;
import com.ferrek27.devolucion.entity.DetalleDevolucion;
import com.ferrek27.devolucion.entity.Devolucion;

public final class DevolucionMapper {

    private DevolucionMapper() {
    }

    public static DevolucionDTO toDTO(Devolucion d) {
        if (d == null) {
            return null;
        }
        return DevolucionDTO.builder()
                .id(d.getId())
                .ventaId(d.getVenta() != null ? d.getVenta().getId() : null)
                .numeroVenta(d.getVenta() != null ? d.getVenta().getNumeroVenta() : null)
                .usuarioNombre(d.getUsuario() != null ? d.getUsuario().getNombre() : null)
                .motivo(d.getMotivo())
                .total(d.getTotal())
                .fecha(d.getFecha())
                .detalles(d.getDetalles() == null ? null : d.getDetalles().stream()
                        .map(DevolucionMapper::toDTO).toList())
                .build();
    }

    public static DevolucionDTO.DetalleDevolucionDTO toDTO(DetalleDevolucion d) {
        return DevolucionDTO.DetalleDevolucionDTO.builder()
                .productoId(d.getProducto() != null ? d.getProducto().getId() : null)
                .productoNombre(d.getProducto() != null ? d.getProducto().getNombre() : null)
                .cantidad(d.getCantidad())
                .precioUnitario(d.getPrecioUnitario())
                .subtotal(d.getSubtotal())
                .build();
    }
}
