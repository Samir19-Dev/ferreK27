package com.ferrek27.inventario.service;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.exception.ResourceNotFoundException;
import com.ferrek27.inventario.dto.MovimientoDTO;
import com.ferrek27.inventario.entity.MovimientoInventario;
import com.ferrek27.inventario.entity.TipoMovimiento;
import com.ferrek27.inventario.mapper.MovimientoMapper;
import com.ferrek27.inventario.repository.MovimientoInventarioRepository;
import com.ferrek27.producto.entity.Producto;
import com.ferrek27.producto.repository.ProductoRepository;
import com.ferrek27.security.SecurityUtils;
import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventarioService {

    private final MovimientoInventarioRepository movimientoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;

    /**
     * Aplica un movimiento al stock. cantidadMovimiento es positiva para entradas
     * y negativa para salidas.
     */
    @Transactional
    public MovimientoInventario registrar(Producto producto, TipoMovimiento tipo, int cantidadMovimiento, String motivo) {
        int anterior = producto.getStock() == null ? 0 : producto.getStock();
        int nuevo = anterior + cantidadMovimiento;
        if (nuevo < 0) {
            throw new BusinessException("Stock insuficiente para el producto " + producto.getNombre()
                    + ". Disponible: " + anterior);
        }
        producto.setStock(nuevo);
        productoRepository.save(producto);

        MovimientoInventario movimiento = MovimientoInventario.builder()
                .producto(producto)
                .tipoMovimiento(tipo)
                .cantidadAnterior(anterior)
                .cantidadMovimiento(cantidadMovimiento)
                .cantidadFinal(nuevo)
                .motivo(motivo)
                .usuario(usuarioActual())
                .build();
        return movimientoRepository.save(movimiento);
    }

    @Transactional
    public MovimientoDTO ajustar(MovimientoDTO.AjusteRequest request) {
        Producto producto = productoRepository.findById(request.getProductoId())
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
        int anterior = producto.getStock();
        int delta = request.getNuevaCantidad() - anterior;
        String motivo = request.getMotivo() == null || request.getMotivo().isBlank()
                ? "Ajuste de inventario" : request.getMotivo();

        MovimientoInventario movimiento = registrar(producto, TipoMovimiento.AJUSTE, delta, motivo);
        auditoriaService.registrar("AJUSTE_INVENTARIO", "Producto", producto.getId(),
                "Stock " + anterior + " -> " + request.getNuevaCantidad() + ". Motivo: " + motivo);
        return MovimientoMapper.toDTO(movimiento);
    }

    @Transactional(readOnly = true)
    public List<MovimientoDTO> listar(Long productoId) {
        List<MovimientoInventario> lista = productoId == null
                ? movimientoRepository.findAllByOrderByFechaMovimientoDesc()
                : movimientoRepository.findByProductoIdOrderByFechaMovimientoDesc(productoId);
        return lista.stream().map(MovimientoMapper::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public List<MovimientoDTO> kardex(Long productoId) {
        return movimientoRepository.findByProductoIdOrderByFechaMovimientoAsc(productoId)
                .stream().map(MovimientoMapper::toDTO).toList();
    }

    private Usuario usuarioActual() {
        return SecurityUtils.currentUsername()
                .flatMap(usuarioRepository::findByUsuario)
                .orElseThrow(() -> new BusinessException("No hay un usuario autenticado para registrar el movimiento"));
    }
}
