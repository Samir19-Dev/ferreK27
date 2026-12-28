package com.ferrek27.compra.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompraRequest {

    @NotNull(message = "El proveedor es obligatorio")
    private Long proveedorId;

    @DecimalMin(value = "0.0", message = "El impuesto no puede ser negativo")
    private BigDecimal impuesto;

    private String observacion;

    @NotEmpty(message = "La compra debe tener al menos un producto")
    @Valid
    private List<ItemCompraRequest> items;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemCompraRequest {
        @NotNull(message = "El producto es obligatorio")
        private Long productoId;

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser mayor a cero")
        private Integer cantidad;

        @NotNull(message = "El precio de compra es obligatorio")
        @DecimalMin(value = "0.0", message = "El precio de compra no puede ser negativo")
        private BigDecimal precioCompra;
    }
}
