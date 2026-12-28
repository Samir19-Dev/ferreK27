package com.ferrek27.producto;

import com.ferrek27.categoria.entity.Categoria;
import com.ferrek27.producto.dto.ProductoDTO;
import com.ferrek27.producto.entity.Producto;
import com.ferrek27.producto.mapper.ProductoMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProductoMapperTest {

    @Test
    void mapeaProductoYCalculaStockBajo() {
        Categoria categoria = Categoria.builder().id(3L).nombre("Herramientas").build();
        Producto producto = Producto.builder()
                .id(1L)
                .codigo("P-001")
                .codigoBarras("7501234567890")
                .nombre("Martillo")
                .categoria(categoria)
                .precioCompra(new BigDecimal("10.00"))
                .precioVenta(new BigDecimal("15.50"))
                .stock(2)
                .stockMinimo(5)
                .impuesto(new BigDecimal("19.00"))
                .estado(true)
                .build();

        ProductoDTO dto = ProductoMapper.toDTO(producto);

        assertEquals(1L, dto.getId());
        assertEquals("P-001", dto.getCodigo());
        assertEquals("Herramientas", dto.getCategoriaNombre());
        assertEquals(3L, dto.getCategoriaId());
        assertTrue(dto.getStockBajo());
        assertEquals(new BigDecimal("15.50"), dto.getPrecioVenta());
    }

    @Test
    void retornaNullCuandoElProductoEsNulo() {
        assertNull(ProductoMapper.toDTO(null));
    }
}
