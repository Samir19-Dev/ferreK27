package com.ferrek27.configuracion.service;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.configuracion.dto.ConfiguracionDTO;
import com.ferrek27.configuracion.entity.Configuracion;
import com.ferrek27.configuracion.repository.ConfiguracionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ConfiguracionService {

    private final ConfiguracionRepository configuracionRepository;
    private final AuditoriaService auditoriaService;

    public Configuracion obtenerEntidad() {
        return configuracionRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> Configuracion.builder()
                        .nombre("FerreK27")
                        .mensajeComprobante("Gracias por su compra")
                        .impuestoPorDefecto(BigDecimal.ZERO)
                        .build());
    }

    public ConfiguracionDTO obtener() {
        Configuracion c = obtenerEntidad();
        return toDTO(c);
    }

    @Transactional
    public ConfiguracionDTO actualizar(ConfiguracionDTO request) {
        Configuracion c = configuracionRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> Configuracion.builder().build());
        c.setNombre(request.getNombre());
        c.setNit(request.getNit());
        c.setDireccion(request.getDireccion());
        c.setTelefono(request.getTelefono());
        c.setCorreo(request.getCorreo());
        c.setMensajeComprobante(request.getMensajeComprobante());
        c.setImpuestoPorDefecto(request.getImpuestoPorDefecto() == null
                ? BigDecimal.ZERO : request.getImpuestoPorDefecto());
        configuracionRepository.save(c);
        auditoriaService.registrar("ACTUALIZAR", "Configuracion", c.getId(), "Datos de la ferreteria actualizados");
        return toDTO(c);
    }

    private ConfiguracionDTO toDTO(Configuracion c) {
        return ConfiguracionDTO.builder()
                .id(c.getId())
                .nombre(c.getNombre())
                .nit(c.getNit())
                .direccion(c.getDireccion())
                .telefono(c.getTelefono())
                .correo(c.getCorreo())
                .mensajeComprobante(c.getMensajeComprobante())
                .impuestoPorDefecto(c.getImpuestoPorDefecto())
                .build();
    }
}
