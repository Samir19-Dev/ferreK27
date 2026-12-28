package com.ferrek27.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    @NotBlank(message = "El usuario o correo es obligatorio")
    private String identificador;

    @NotBlank(message = "La contrasena es obligatoria")
    private String contrasena;
}
