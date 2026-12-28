package com.ferrek27.compra.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompraDTO {
    private Long id;
    private String numeroCompra;
    private Long proveedorId;
    private String proveedorNombre;
    private String usuarioNombre;
    private BigDecimal subtotal;
    private BigDecimal impuesto;
    private BigDecimal total;
    private String observacion;
    private LocalDateTime fechaCompra;
    private List<DetalleCompraDTO> detalles;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DetalleCompraDTO {
        private Long productoId;
        private String productoNombre;
        private Integer cantidad;
        private BigDecimal precioCompra;
        private BigDecimal subtotal;
    }
}
