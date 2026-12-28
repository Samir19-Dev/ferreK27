package com.ferrek27.user.controller;

import com.ferrek27.user.dto.UsuarioDTO;
import com.ferrek27.user.dto.UsuarioRequest;
import com.ferrek27.user.service.UsuarioService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public List<UsuarioDTO> listar(@RequestParam(required = false) String rol) {
        if ("EMPLEADO".equalsIgnoreCase(rol)) {
            return usuarioService.listarEmpleados();
        }
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    public UsuarioDTO obtener(@PathVariable Long id) {
        return usuarioService.obtener(id);
    }

    @PostMapping
    public UsuarioDTO crear(@Valid @RequestBody UsuarioRequest request) {
        return usuarioService.crear(request);
    }

    @PutMapping("/{id}")
    public UsuarioDTO actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest request) {
        return usuarioService.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    public UsuarioDTO cambiarEstado(@PathVariable Long id, @RequestParam boolean estado) {
        return usuarioService.cambiarEstado(id, estado);
    }

    @DeleteMapping("/{id}")
    public UsuarioDTO desactivar(@PathVariable Long id) {
        return usuarioService.cambiarEstado(id, false);
    }
}
