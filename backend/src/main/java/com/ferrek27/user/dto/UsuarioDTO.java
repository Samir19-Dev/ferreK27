package com.ferrek27.user.dto;

import com.ferrek27.user.Rol;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UsuarioDTO {
    private Long id;
    private String nombre;
    private String documento;
    private String telefono;
    private String correo;
    private String usuario;
    private Rol rol;
    private Boolean estado;
    private Boolean debeCambiarContrasena;
    private LocalDateTime fechaCreacion;
}
