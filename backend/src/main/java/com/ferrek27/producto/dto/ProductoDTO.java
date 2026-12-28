package com.ferrek27.producto.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductoDTO {
    private Long id;
    private String codigo;
    private String codigoBarras;
    private String nombre;
    private String descripcion;
    private Long categoriaId;
    private String categoriaNombre;
    private Long proveedorId;
    private String proveedorNombre;
    private String marca;
    private String unidadMedida;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal precioCompra;

    private BigDecimal precioVenta;
    private Integer stock;
    private Integer stockMinimo;
    private BigDecimal impuesto;
    private String imagen;
    private Boolean estado;
    private Boolean stockBajo;
    private LocalDateTime fechaCreacion;
}
