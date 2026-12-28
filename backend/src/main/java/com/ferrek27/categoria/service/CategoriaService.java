package com.ferrek27.categoria.service;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.categoria.dto.CategoriaDTO;
import com.ferrek27.categoria.dto.CategoriaRequest;
import com.ferrek27.categoria.entity.Categoria;
import com.ferrek27.categoria.mapper.CategoriaMapper;
import com.ferrek27.categoria.repository.CategoriaRepository;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final AuditoriaService auditoriaService;

    public List<CategoriaDTO> listar(Boolean soloActivas) {
        List<Categoria> lista = Boolean.TRUE.equals(soloActivas)
                ? categoriaRepository.findByEstadoTrueOrderByNombreAsc()
                : categoriaRepository.findAllByOrderByNombreAsc();
        return lista.stream().map(CategoriaMapper::toDTO).toList();
    }

    @Transactional
    public CategoriaDTO crear(CategoriaRequest request) {
        categoriaRepository.findByNombreIgnoreCase(request.getNombre()).ifPresent(c -> {
            throw new BusinessException("Ya existe una categoria con ese nombre");
        });
        Categoria categoria = Categoria.builder()
                .nombre(request.getNombre())
                .descripcion(request.getDescripcion())
                .estado(request.getEstado() == null || request.getEstado())
                .build();
        categoriaRepository.save(categoria);
        auditoriaService.registrar("CREAR", "Categoria", categoria.getId(), "Categoria: " + categoria.getNombre());
        return CategoriaMapper.toDTO(categoria);
    }

    @Transactional
    public CategoriaDTO actualizar(Long id, CategoriaRequest request) {
        Categoria categoria = buscar(id);
        categoriaRepository.findByNombreIgnoreCase(request.getNombre())
                .filter(c -> !c.getId().equals(id))
                .ifPresent(c -> {
                    throw new BusinessException("Ya existe una categoria con ese nombre");
                });
        categoria.setNombre(request.getNombre());
        categoria.setDescripcion(request.getDescripcion());
        if (request.getEstado() != null) {
            categoria.setEstado(request.getEstado());
        }
        categoriaRepository.save(categoria);
        auditoriaService.registrar("ACTUALIZAR", "Categoria", categoria.getId(), "Categoria: " + categoria.getNombre());
        return CategoriaMapper.toDTO(categoria);
    }

    @Transactional
    public CategoriaDTO cambiarEstado(Long id, boolean estado) {
        Categoria categoria = buscar(id);
        categoria.setEstado(estado);
        categoriaRepository.save(categoria);
        auditoriaService.registrar(estado ? "ACTIVAR" : "DESACTIVAR", "Categoria", id, "Categoria: " + categoria.getNombre());
        return CategoriaMapper.toDTO(categoria);
    }

    private Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria no encontrada con id " + id));
    }
}
