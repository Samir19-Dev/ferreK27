package com.ferrek27.devolucion.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DevolucionDTO {
    private Long id;
    private Long ventaId;
    private String numeroVenta;
    private String usuarioNombre;
    private String motivo;
    private BigDecimal total;
    private LocalDateTime fecha;
    private List<DetalleDevolucionDTO> detalles;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DetalleDevolucionDTO {
        private Long productoId;
        private String productoNombre;
        private Integer cantidad;
        private BigDecimal precioUnitario;
        private BigDecimal subtotal;
    }
}
