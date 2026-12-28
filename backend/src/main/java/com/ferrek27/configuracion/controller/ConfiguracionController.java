package com.ferrek27.configuracion.controller;

import com.ferrek27.configuracion.dto.ConfiguracionDTO;
import com.ferrek27.configuracion.service.ConfiguracionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/configuracion")
@RequiredArgsConstructor
@Tag(name = "Configuracion")
public class ConfiguracionController {

    private final ConfiguracionService configuracionService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','EMPLEADO')")
    public ConfiguracionDTO obtener() {
        return configuracionService.obtener();
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ConfiguracionDTO actualizar(@Valid @RequestBody ConfiguracionDTO request) {
        return configuracionService.actualizar(request);
    }
}
