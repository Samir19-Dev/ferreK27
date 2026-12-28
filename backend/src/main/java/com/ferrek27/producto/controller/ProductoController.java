package com.ferrek27.producto.controller;

import com.ferrek27.producto.dto.ProductoDTO;
import com.ferrek27.producto.dto.ProductoRequest;
import com.ferrek27.producto.service.ProductoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
@Tag(name = "Productos")
public class ProductoController {

    private final ProductoService productoService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','EMPLEADO')")
    public List<ProductoDTO> listar(@RequestParam(required = false) String texto,
                                    @RequestParam(required = false) Long categoriaId,
                                    @RequestParam(required = false) Boolean estado,
                                    @RequestParam(defaultValue = "false") boolean stockBajo) {
        return productoService.listar(texto, categoriaId, estado, stockBajo);
    }

    @GetMapping("/buscar")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLEADO')")
    public List<ProductoDTO> buscar(@RequestParam String texto) {
        return productoService.buscar(texto);
    }

    @GetMapping("/stock-bajo")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProductoDTO> stockBajo() {
        return productoService.stockBajo();
    }

    @GetMapping("/agotados")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProductoDTO> agotados() {
        return productoService.agotados();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLEADO')")
    public ProductoDTO obtener(@PathVariable Long id) {
        return productoService.obtener(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ProductoDTO crear(@Valid @RequestBody ProductoRequest request) {
        return productoService.crear(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductoDTO actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest request) {
        return productoService.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductoDTO cambiarEstado(@PathVariable Long id, @RequestParam boolean estado) {
        return productoService.cambiarEstado(id, estado);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void eliminar(@PathVariable Long id) {
        productoService.eliminar(id);
    }
}
