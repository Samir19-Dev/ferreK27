package com.ferrek27.compra.controller;

import com.ferrek27.compra.dto.CompraDTO;
import com.ferrek27.compra.dto.CompraRequest;
import com.ferrek27.compra.service.CompraService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/compras")
@RequiredArgsConstructor
@Tag(name = "Compras")
@PreAuthorize("hasRole('ADMIN')")
public class CompraController {

    private final CompraService compraService;

    @GetMapping
    public List<CompraDTO> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {
        return compraService.listar(desde, hasta);
    }

    @PostMapping
    public CompraDTO registrar(@Valid @RequestBody CompraRequest request) {
        return compraService.registrar(request);
    }
}
