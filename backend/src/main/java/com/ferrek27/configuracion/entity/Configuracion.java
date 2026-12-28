package com.ferrek27.configuracion.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "configuracion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Configuracion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(length = 50)
    private String nit;

    @Column(length = 255)
    private String direccion;

    @Column(length = 50)
    private String telefono;

    @Column(length = 150)
    private String correo;

    @Column(name = "mensaje_comprobante", length = 500)
    private String mensajeComprobante;

    @Column(name = "impuesto_por_defecto", nullable = false, precision = 6, scale = 2)
    private BigDecimal impuestoPorDefecto;
}
