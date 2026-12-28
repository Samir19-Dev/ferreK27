package com.ferrek27.proveedor.controller;

import com.ferrek27.proveedor.dto.ProveedorDTO;
import com.ferrek27.proveedor.dto.ProveedorRequest;
import com.ferrek27.proveedor.service.ProveedorService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
@RequiredArgsConstructor
@Tag(name = "Proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','EMPLEADO')")
    public List<ProveedorDTO> listar(@RequestParam(required = false) Boolean soloActivos) {
        return proveedorService.listar(soloActivos);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ProveedorDTO crear(@Valid @RequestBody ProveedorRequest request) {
        return proveedorService.crear(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProveedorDTO actualizar(@PathVariable Long id, @Valid @RequestBody ProveedorRequest request) {
        return proveedorService.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ProveedorDTO cambiarEstado(@PathVariable Long id, @RequestParam boolean estado) {
        return proveedorService.cambiarEstado(id, estado);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProveedorDTO desactivar(@PathVariable Long id) {
        return proveedorService.cambiarEstado(id, false);
    }
}
