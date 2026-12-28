package com.ferrek27.configuracion.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfiguracionDTO {
    private Long id;

    @NotBlank(message = "El nombre de la ferreteria es obligatorio")
    private String nombre;

    private String nit;
    private String direccion;
    private String telefono;
    private String correo;
    private String mensajeComprobante;
    private BigDecimal impuestoPorDefecto;
}
