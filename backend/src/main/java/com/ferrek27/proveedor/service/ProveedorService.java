package com.ferrek27.proveedor.service;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.exception.ResourceNotFoundException;
import com.ferrek27.proveedor.dto.ProveedorDTO;
import com.ferrek27.proveedor.dto.ProveedorRequest;
import com.ferrek27.proveedor.entity.Proveedor;
import com.ferrek27.proveedor.mapper.ProveedorMapper;
import com.ferrek27.proveedor.repository.ProveedorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final AuditoriaService auditoriaService;

    public List<ProveedorDTO> listar(Boolean soloActivos) {
        List<Proveedor> lista = Boolean.TRUE.equals(soloActivos)
                ? proveedorRepository.findByEstadoTrueOrderByNombreAsc()
                : proveedorRepository.findAllByOrderByNombreAsc();
        return lista.stream().map(ProveedorMapper::toDTO).toList();
    }

    @Transactional
    public ProveedorDTO crear(ProveedorRequest request) {
        validarNit(request.getNit(), null);
        Proveedor proveedor = Proveedor.builder()
                .nombre(request.getNombre())
                .nit(request.getNit())
                .telefono(request.getTelefono())
                .correo(request.getCorreo())
                .direccion(request.getDireccion())
                .estado(request.getEstado() == null || request.getEstado())
                .build();
        proveedorRepository.save(proveedor);
        auditoriaService.registrar("CREAR", "Proveedor", proveedor.getId(), "Proveedor: " + proveedor.getNombre());
        return ProveedorMapper.toDTO(proveedor);
    }

    @Transactional
    public ProveedorDTO actualizar(Long id, ProveedorRequest request) {
        Proveedor proveedor = buscar(id);
        validarNit(request.getNit(), id);
        proveedor.setNombre(request.getNombre());
        proveedor.setNit(request.getNit());
        proveedor.setTelefono(request.getTelefono());
        proveedor.setCorreo(request.getCorreo());
        proveedor.setDireccion(request.getDireccion());
        if (request.getEstado() != null) {
            proveedor.setEstado(request.getEstado());
        }
        proveedorRepository.save(proveedor);
        auditoriaService.registrar("ACTUALIZAR", "Proveedor", proveedor.getId(), "Proveedor: " + proveedor.getNombre());
        return ProveedorMapper.toDTO(proveedor);
    }

    @Transactional
    public ProveedorDTO cambiarEstado(Long id, boolean estado) {
        Proveedor proveedor = buscar(id);
        proveedor.setEstado(estado);
        proveedorRepository.save(proveedor);
        auditoriaService.registrar(estado ? "ACTIVAR" : "DESACTIVAR", "Proveedor", id, "Proveedor: " + proveedor.getNombre());
        return ProveedorMapper.toDTO(proveedor);
    }

    private void validarNit(String nit, Long idActual) {
        if (nit == null || nit.isBlank()) {
            return;
        }
        proveedorRepository.findByNit(nit)
                .filter(p -> !p.getId().equals(idActual))
                .ifPresent(p -> {
                    throw new BusinessException("Ya existe un proveedor con ese NIT");
                });
    }

    private Proveedor buscar(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado con id " + id));
    }
}
