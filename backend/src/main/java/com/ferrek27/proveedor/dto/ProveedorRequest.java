package com.ferrek27.proveedor.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProveedorRequest {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    private String nit;
    private String telefono;
    private String correo;
    private String direccion;
    private Boolean estado;
}
