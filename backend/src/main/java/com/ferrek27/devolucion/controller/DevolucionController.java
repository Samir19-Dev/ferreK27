package com.ferrek27.devolucion.controller;

import com.ferrek27.devolucion.dto.DevolucionDTO;
import com.ferrek27.devolucion.dto.DevolucionRequest;
import com.ferrek27.devolucion.service.DevolucionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devoluciones")
@RequiredArgsConstructor
@Tag(name = "Devoluciones")
@PreAuthorize("hasRole('ADMIN')")
public class DevolucionController {

    private final DevolucionService devolucionService;

    @GetMapping
    public List<DevolucionDTO> listar() {
        return devolucionService.listar();
    }

    @PostMapping
    public DevolucionDTO registrar(@Valid @RequestBody DevolucionRequest request) {
        return devolucionService.registrar(request);
    }
}
