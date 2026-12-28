package com.ferrek27.devolucion.service;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.devolucion.dto.DevolucionDTO;
import com.ferrek27.devolucion.dto.DevolucionRequest;
import com.ferrek27.devolucion.entity.DetalleDevolucion;
import com.ferrek27.devolucion.entity.Devolucion;
import com.ferrek27.devolucion.mapper.DevolucionMapper;
import com.ferrek27.devolucion.repository.DetalleDevolucionRepository;
import com.ferrek27.devolucion.repository.DevolucionRepository;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.exception.ResourceNotFoundException;
import com.ferrek27.inventario.entity.TipoMovimiento;
import com.ferrek27.inventario.service.InventarioService;
import com.ferrek27.security.SecurityUtils;
import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.repository.UsuarioRepository;
import com.ferrek27.venta.entity.DetalleVenta;
import com.ferrek27.venta.entity.EstadoVenta;
import com.ferrek27.venta.entity.Venta;
import com.ferrek27.venta.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DevolucionService {

    private final DevolucionRepository devolucionRepository;
    private final DetalleDevolucionRepository detalleDevolucionRepository;
    private final VentaRepository ventaRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioService inventarioService;
    private final AuditoriaService auditoriaService;

    @Transactional
    public DevolucionDTO registrar(DevolucionRequest request) {
        Venta venta = ventaRepository.findById(request.getVentaId())
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada"));
        if (venta.getEstado() == EstadoVenta.ANULADA) {
            throw new BusinessException("No se pueden registrar devoluciones de una venta anulada");
        }

        Usuario usuario = SecurityUtils.currentUsername()
                .flatMap(usuarioRepository::findByUsuario)
                .orElseThrow(() -> new BusinessException("No hay un usuario autenticado"));

        Devolucion devolucion = Devolucion.builder()
                .venta(venta)
                .usuario(usuario)
                .motivo(request.getMotivo())
                .total(BigDecimal.ZERO)
                .fecha(LocalDateTime.now())
                .build();

        BigDecimal total = BigDecimal.ZERO;

        for (DevolucionRequest.ItemDevolucionRequest item : request.getItems()) {
            DetalleVenta detalle = venta.getDetalles().stream()
                    .filter(d -> d.getProducto().getId().equals(item.getProductoId()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException("El producto no pertenece a la venta seleccionada"));

            Integer yaDevuelto = detalleDevolucionRepository.sumCantidadDevuelta(venta.getId(), item.getProductoId());
            int disponible = detalle.getCantidad() - (yaDevuelto == null ? 0 : yaDevuelto);
            if (item.getCantidad() > disponible) {
                throw new BusinessException("La cantidad a devolver de " + detalle.getProducto().getNombre()
                        + " supera lo disponible (" + disponible + ")");
            }

            BigDecimal subtotal = detalle.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(item.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            total = total.add(subtotal);

            devolucion.addDetalle(DetalleDevolucion.builder()
                    .producto(detalle.getProducto())
                    .cantidad(item.getCantidad())
                    .precioUnitario(detalle.getPrecioUnitario())
                    .subtotal(subtotal)
                    .build());

            inventarioService.registrar(detalle.getProducto(), TipoMovimiento.DEVOLUCION,
                    item.getCantidad(), "Devolucion venta " + venta.getNumeroVenta() + ". Motivo: " + request.getMotivo());
        }

        devolucion.setTotal(total);
        devolucionRepository.save(devolucion);
        auditoriaService.registrar("REGISTRAR_DEVOLUCION", "Devolucion", devolucion.getId(),
                "Devolucion de venta " + venta.getNumeroVenta() + " por " + total + ". Motivo: " + request.getMotivo());
        return DevolucionMapper.toDTO(devolucion);
    }

    @Transactional(readOnly = true)
    public List<DevolucionDTO> listar() {
        return devolucionRepository.findAllByOrderByFechaDesc()
                .stream().map(DevolucionMapper::toDTO).toList();
    }
}
