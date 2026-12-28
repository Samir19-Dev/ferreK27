package com.ferrek27.inventario.controller;

import com.ferrek27.inventario.dto.MovimientoDTO;
import com.ferrek27.inventario.service.InventarioService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventario")
@RequiredArgsConstructor
@Tag(name = "Inventario")
@PreAuthorize("hasRole('ADMIN')")
public class InventarioController {

    private final InventarioService inventarioService;

    @GetMapping("/movimientos")
    public List<MovimientoDTO> movimientos(@RequestParam(required = false) Long productoId) {
        return inventarioService.listar(productoId);
    }

    @PostMapping("/ajuste")
    public MovimientoDTO ajustar(@Valid @RequestBody MovimientoDTO.AjusteRequest request) {
        return inventarioService.ajustar(request);
    }

    @GetMapping("/kardex/{productoId}")
    public List<MovimientoDTO> kardex(@PathVariable Long productoId) {
        return inventarioService.kardex(productoId);
    }
}
