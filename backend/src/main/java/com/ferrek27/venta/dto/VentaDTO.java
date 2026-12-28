package com.ferrek27.venta.dto;

import com.ferrek27.venta.entity.EstadoVenta;
import com.ferrek27.venta.entity.MetodoPago;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VentaDTO {
    private Long id;
    private String numeroVenta;
    private Long usuarioId;
    private String usuarioNombre;
    private String clienteNombre;
    private BigDecimal subtotal;
    private BigDecimal impuesto;
    private BigDecimal descuento;
    private BigDecimal total;
    private BigDecimal montoRecibido;
    private BigDecimal cambio;
    private MetodoPago metodoPago;
    private EstadoVenta estado;
    private LocalDateTime fechaVenta;
    private List<DetalleVentaDTO> detalles;
}
