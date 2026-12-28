package com.ferrek27.devolucion.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DevolucionRequest {

    @NotNull(message = "La venta es obligatoria")
    private Long ventaId;

    @NotBlank(message = "El motivo es obligatorio")
    private String motivo;

    @NotEmpty(message = "Debe indicar al menos un producto a devolver")
    @Valid
    private List<ItemDevolucionRequest> items;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemDevolucionRequest {
        @NotNull(message = "El producto es obligatorio")
        private Long productoId;

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser mayor a cero")
        private Integer cantidad;
    }
}
