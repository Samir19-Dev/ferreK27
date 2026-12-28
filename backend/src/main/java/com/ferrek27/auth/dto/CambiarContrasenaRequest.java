package com.ferrek27.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CambiarContrasenaRequest {

    @NotBlank(message = "La contrasena actual es obligatoria")
    private String contrasenaActual;

    @NotBlank(message = "La nueva contrasena es obligatoria")
    private String contrasenaNueva;
}
