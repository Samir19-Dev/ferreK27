package com.ferrek27.compra.mapper;

import com.ferrek27.compra.dto.CompraDTO;
import com.ferrek27.compra.entity.Compra;
import com.ferrek27.compra.entity.DetalleCompra;

public final class CompraMapper {

    private CompraMapper() {
    }

    public static CompraDTO toDTO(Compra c) {
        if (c == null) {
            return null;
        }
        return CompraDTO.builder()
                .id(c.getId())
                .numeroCompra(c.getNumeroCompra())
                .proveedorId(c.getProveedor() != null ? c.getProveedor().getId() : null)
                .proveedorNombre(c.getProveedor() != null ? c.getProveedor().getNombre() : null)
                .usuarioNombre(c.getUsuario() != null ? c.getUsuario().getNombre() : null)
                .subtotal(c.getSubtotal())
                .impuesto(c.getImpuesto())
                .total(c.getTotal())
                .observacion(c.getObservacion())
                .fechaCompra(c.getFechaCompra())
                .detalles(c.getDetalles() == null ? null : c.getDetalles().stream().map(CompraMapper::toDTO).toList())
                .build();
    }

    public static CompraDTO.DetalleCompraDTO toDTO(DetalleCompra d) {
        return CompraDTO.DetalleCompraDTO.builder()
                .productoId(d.getProducto() != null ? d.getProducto().getId() : null)
                .productoNombre(d.getProducto() != null ? d.getProducto().getNombre() : null)
                .cantidad(d.getCantidad())
                .precioCompra(d.getPrecioCompra())
                .subtotal(d.getSubtotal())
                .build();
    }
}
