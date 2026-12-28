package com.ferrek27.proveedor.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProveedorDTO {
    private Long id;
    private String nombre;
    private String nit;
    private String telefono;
    private String correo;
    private String direccion;
    private Boolean estado;
    private LocalDateTime fechaCreacion;
}
