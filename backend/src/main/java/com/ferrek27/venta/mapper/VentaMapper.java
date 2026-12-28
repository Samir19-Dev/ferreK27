package com.ferrek27.venta.mapper;

import com.ferrek27.venta.dto.DetalleVentaDTO;
import com.ferrek27.venta.dto.VentaDTO;
import com.ferrek27.venta.entity.DetalleVenta;
import com.ferrek27.venta.entity.Venta;

public final class VentaMapper {

    private VentaMapper() {
    }

    public static VentaDTO toDTO(Venta v) {
        if (v == null) {
            return null;
        }
        return VentaDTO.builder()
                .id(v.getId())
                .numeroVenta(v.getNumeroVenta())
                .usuarioId(v.getUsuario() != null ? v.getUsuario().getId() : null)
                .usuarioNombre(v.getUsuario() != null ? v.getUsuario().getNombre() : null)
                .clienteNombre(v.getClienteNombre())
                .subtotal(v.getSubtotal())
                .impuesto(v.getImpuesto())
                .descuento(v.getDescuento())
                .total(v.getTotal())
                .montoRecibido(v.getMontoRecibido())
                .cambio(v.getCambio())
                .metodoPago(v.getMetodoPago())
                .estado(v.getEstado())
                .fechaVenta(v.getFechaVenta())
                .detalles(v.getDetalles() == null ? null : v.getDetalles().stream().map(VentaMapper::toDTO).toList())
                .build();
    }

    public static DetalleVentaDTO toDTO(DetalleVenta d) {
        return DetalleVentaDTO.builder()
                .id(d.getId())
                .productoId(d.getProducto() != null ? d.getProducto().getId() : null)
                .productoNombre(d.getProducto() != null ? d.getProducto().getNombre() : null)
                .productoCodigo(d.getProducto() != null ? d.getProducto().getCodigo() : null)
                .cantidad(d.getCantidad())
                .precioUnitario(d.getPrecioUnitario())
                .subtotal(d.getSubtotal())
                .build();
    }
}
