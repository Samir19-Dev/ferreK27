package com.ferrek27.categoria.controller;

import com.ferrek27.categoria.dto.CategoriaDTO;
import com.ferrek27.categoria.dto.CategoriaRequest;
import com.ferrek27.categoria.service.CategoriaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
@Tag(name = "Categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','EMPLEADO')")
    public List<CategoriaDTO> listar(@RequestParam(required = false) Boolean soloActivas) {
        return categoriaService.listar(soloActivas);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public CategoriaDTO crear(@Valid @RequestBody CategoriaRequest request) {
        return categoriaService.crear(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoriaDTO actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest request) {
        return categoriaService.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoriaDTO cambiarEstado(@PathVariable Long id, @RequestParam boolean estado) {
        return categoriaService.cambiarEstado(id, estado);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoriaDTO desactivar(@PathVariable Long id) {
        return categoriaService.cambiarEstado(id, false);
    }
}
