package com.ferrek27.auditoria.controller;

import com.ferrek27.auditoria.entity.Auditoria;
import com.ferrek27.auditoria.repository.AuditoriaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auditoria")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AuditoriaController {

    private final AuditoriaRepository auditoriaRepository;

    @GetMapping
    public List<Map<String, Object>> listar(@RequestParam(defaultValue = "100") int limite) {
        return auditoriaRepository.findAllByOrderByFechaDesc(PageRequest.of(0, Math.min(limite, 500)))
                .stream()
                .map(a -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", a.getId());
                    map.put("accion", a.getAccion());
                    map.put("entidad", a.getEntidad());
                    map.put("entidadId", a.getEntidadId());
                    map.put("detalle", a.getDetalle());
                    map.put("fecha", a.getFecha());
                    map.put("usuario", a.getUsuario() != null ? a.getUsuario().getNombre() : "Sistema");
                    return map;
                })
                .toList();
    }
}
