package com.ferrek27.producto.mapper;

import com.ferrek27.producto.dto.ProductoDTO;
import com.ferrek27.producto.entity.Producto;

public final class ProductoMapper {

    private ProductoMapper() {
    }

    public static ProductoDTO toDTO(Producto p) {
        if (p == null) {
            return null;
        }
        return ProductoDTO.builder()
                .id(p.getId())
                .codigo(p.getCodigo())
                .codigoBarras(p.getCodigoBarras())
                .nombre(p.getNombre())
                .descripcion(p.getDescripcion())
                .categoriaId(p.getCategoria() != null ? p.getCategoria().getId() : null)
                .categoriaNombre(p.getCategoria() != null ? p.getCategoria().getNombre() : null)
                .proveedorId(p.getProveedor() != null ? p.getProveedor().getId() : null)
                .proveedorNombre(p.getProveedor() != null ? p.getProveedor().getNombre() : null)
                .marca(p.getMarca())
                .unidadMedida(p.getUnidadMedida())
                .precioCompra(p.getPrecioCompra())
                .precioVenta(p.getPrecioVenta())
                .stock(p.getStock())
                .stockMinimo(p.getStockMinimo())
                .impuesto(p.getImpuesto())
                .imagen(p.getImagen())
                .estado(p.getEstado())
                .stockBajo(p.getStock() != null && p.getStockMinimo() != null && p.getStock() <= p.getStockMinimo())
                .fechaCreacion(p.getFechaCreacion())
                .build();
    }
}
