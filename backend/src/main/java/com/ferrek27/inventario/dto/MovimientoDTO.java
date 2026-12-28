package com.ferrek27.inventario.dto;

import com.ferrek27.inventario.entity.TipoMovimiento;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MovimientoDTO {
    private Long id;
    private Long productoId;
    private String productoNombre;
    private String productoCodigo;
    private TipoMovimiento tipoMovimiento;
    private Integer cantidadAnterior;
    private Integer cantidadMovimiento;
    private Integer cantidadFinal;
    private String motivo;
    private String usuario;
    private LocalDateTime fechaMovimiento;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AjusteRequest {
        @NotNull(message = "El producto es obligatorio")
        private Long productoId;

        @NotNull(message = "La nueva cantidad es obligatoria")
        @Min(value = 0, message = "La cantidad no puede ser negativa")
        private Integer nuevaCantidad;

        private String motivo;
    }
}
