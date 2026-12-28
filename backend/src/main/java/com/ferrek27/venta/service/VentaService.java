package com.ferrek27.venta.service;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.exception.ResourceNotFoundException;
import com.ferrek27.inventario.entity.TipoMovimiento;
import com.ferrek27.inventario.service.InventarioService;
import com.ferrek27.producto.entity.Producto;
import com.ferrek27.producto.repository.ProductoRepository;
import com.ferrek27.security.SecurityUtils;
import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.repository.UsuarioRepository;
import com.ferrek27.venta.dto.VentaDTO;
import com.ferrek27.venta.dto.VentaRequest;
import com.ferrek27.venta.entity.DetalleVenta;
import com.ferrek27.venta.entity.EstadoVenta;
import com.ferrek27.venta.entity.MetodoPago;
import com.ferrek27.venta.entity.Venta;
import com.ferrek27.venta.mapper.VentaMapper;
import com.ferrek27.venta.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VentaService {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final VentaRepository ventaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioService inventarioService;
    private final AuditoriaService auditoriaService;
    private final ComprobanteService comprobanteService;

    @Transactional
    public VentaDTO registrar(VentaRequest request) {
        Usuario usuario = usuarioActual();
        boolean admin = esAdmin();

        BigDecimal descuento = request.getDescuento() == null ? BigDecimal.ZERO : request.getDescuento();
        if (!admin && descuento.compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException("Solo el administrador puede aplicar descuentos");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal impuesto = BigDecimal.ZERO;
        List<DetalleVenta> detalles = new ArrayList<>();

        for (VentaRequest.ItemVentaRequest item : request.getItems()) {
            Producto producto = productoRepository.findById(item.getProductoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id " + item.getProductoId()));

            if (!Boolean.TRUE.equals(producto.getEstado())) {
                throw new BusinessException("El producto " + producto.getNombre() + " esta inactivo");
            }
            if (producto.getStock() == null || producto.getStock() < item.getCantidad()) {
                throw new BusinessException("Stock insuficiente para " + producto.getNombre()
                        + ". Disponible: " + (producto.getStock() == null ? 0 : producto.getStock()));
            }

            BigDecimal lineaSubtotal = producto.getPrecioVenta().multiply(BigDecimal.valueOf(item.getCantidad()));
            BigDecimal tasa = producto.getImpuesto() == null ? BigDecimal.ZERO : producto.getImpuesto();
            BigDecimal lineaImpuesto = lineaSubtotal.multiply(tasa).divide(CIEN, 2, RoundingMode.HALF_UP);

            subtotal = subtotal.add(lineaSubtotal);
            impuesto = impuesto.add(lineaImpuesto);

            detalles.add(DetalleVenta.builder()
                    .producto(producto)
                    .cantidad(item.getCantidad())
                    .precioUnitario(producto.getPrecioVenta())
                    .subtotal(money(lineaSubtotal))
                    .build());
        }

        subtotal = money(subtotal);
        impuesto = money(impuesto);
        descuento = money(descuento);
        BigDecimal total = money(subtotal.add(impuesto).subtract(descuento));
        if (total.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("El descuento no puede superar el total de la venta");
        }

        BigDecimal montoRecibido = request.getMontoRecibido();
        BigDecimal cambio = null;
        if ((request.getMetodoPago() == MetodoPago.EFECTIVO || request.getMetodoPago() == MetodoPago.MIXTO)
                && montoRecibido != null) {
            if (montoRecibido.compareTo(total) < 0) {
                throw new BusinessException("El monto recibido es menor al total de la venta");
            }
            cambio = money(montoRecibido.subtract(total));
        }

        Venta venta = Venta.builder()
                .numeroVenta("TMP-" + UUID.randomUUID().toString().substring(0, 18))
                .usuario(usuario)
                .clienteNombre(request.getClienteNombre())
                .subtotal(subtotal)
                .impuesto(impuesto)
                .descuento(descuento)
                .total(total)
                .montoRecibido(montoRecibido)
                .cambio(cambio)
                .metodoPago(request.getMetodoPago())
                .estado(EstadoVenta.COMPLETADA)
                .fechaVenta(LocalDateTime.now())
                .build();
        detalles.forEach(venta::addDetalle);
        ventaRepository.save(venta);

        venta.setNumeroVenta("V-" + String.format("%06d", venta.getId()));
        ventaRepository.save(venta);

        for (DetalleVenta detalle : detalles) {
            inventarioService.registrar(detalle.getProducto(), TipoMovimiento.SALIDA,
                    -detalle.getCantidad(), "Venta " + venta.getNumeroVenta());
        }

        auditoriaService.registrar("REGISTRAR_VENTA", "Venta", venta.getId(),
                "Venta " + venta.getNumeroVenta() + " por " + total);

        return VentaMapper.toDTO(venta);
    }

    @Transactional(readOnly = true)
    public List<VentaDTO> listar(LocalDateTime desde, LocalDateTime hasta) {
        Usuario usuario = usuarioActual();
        boolean admin = esAdmin();
        List<Venta> ventas;
        if (desde != null && hasta != null) {
            ventas = admin
                    ? ventaRepository.findByFechaVentaBetweenOrderByFechaVentaDesc(desde, hasta)
                    : ventaRepository.findByUsuarioIdAndFechaVentaBetweenOrderByFechaVentaDesc(usuario.getId(), desde, hasta);
        } else {
            ventas = admin
                    ? ventaRepository.findAllByOrderByFechaVentaDesc()
                    : ventaRepository.findByUsuarioIdOrderByFechaVentaDesc(usuario.getId());
        }
        return ventas.stream().map(VentaMapper::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public VentaDTO obtener(Long id) {
        Venta venta = buscar(id);
        validarAcceso(venta);
        return VentaMapper.toDTO(venta);
    }

    @Transactional
    public VentaDTO anular(Long id, String motivo) {
        Venta venta = buscar(id);
        if (venta.getEstado() == EstadoVenta.ANULADA) {
            throw new BusinessException("La venta ya se encuentra anulada");
        }
        for (DetalleVenta detalle : venta.getDetalles()) {
            inventarioService.registrar(detalle.getProducto(), TipoMovimiento.ENTRADA,
                    detalle.getCantidad(), "Anulacion venta " + venta.getNumeroVenta() + ". Motivo: " + motivo);
        }
        venta.setEstado(EstadoVenta.ANULADA);
        ventaRepository.save(venta);
        auditoriaService.registrar("ANULAR_VENTA", "Venta", venta.getId(),
                "Venta " + venta.getNumeroVenta() + " anulada. Motivo: " + motivo);
        return VentaMapper.toDTO(venta);
    }

    @Transactional(readOnly = true)
    public Venta buscarEntidad(Long id) {
        Venta venta = buscar(id);
        validarAcceso(venta);
        return venta;
    }

    @Transactional(readOnly = true)
    public byte[] comprobante(Long id) {
        Venta venta = buscar(id);
        validarAcceso(venta);
        return comprobanteService.generar(venta);
    }

    private Venta buscar(Long id) {
        return ventaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con id " + id));
    }

    private void validarAcceso(Venta venta) {
        if (esAdmin()) {
            return;
        }
        Usuario usuario = usuarioActual();
        if (!venta.getUsuario().getId().equals(usuario.getId())) {
            throw new AccessDeniedException("No puede consultar ventas de otros usuarios");
        }
    }

    private Usuario usuarioActual() {
        return SecurityUtils.currentUsername()
                .flatMap(usuarioRepository::findByUsuario)
                .orElseThrow(() -> new BusinessException("No hay un usuario autenticado"));
    }

    private boolean esAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private BigDecimal money(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }
}
