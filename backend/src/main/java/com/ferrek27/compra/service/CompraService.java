package com.ferrek27.compra.service;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.compra.dto.CompraDTO;
import com.ferrek27.compra.dto.CompraRequest;
import com.ferrek27.compra.entity.Compra;
import com.ferrek27.compra.entity.DetalleCompra;
import com.ferrek27.compra.mapper.CompraMapper;
import com.ferrek27.compra.repository.CompraRepository;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.exception.ResourceNotFoundException;
import com.ferrek27.inventario.entity.TipoMovimiento;
import com.ferrek27.inventario.service.InventarioService;
import com.ferrek27.producto.entity.Producto;
import com.ferrek27.producto.repository.ProductoRepository;
import com.ferrek27.proveedor.entity.Proveedor;
import com.ferrek27.proveedor.repository.ProveedorRepository;
import com.ferrek27.security.SecurityUtils;
import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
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
public class CompraService {

    private final CompraRepository compraRepository;
    private final ProductoRepository productoRepository;
    private final ProveedorRepository proveedorRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioService inventarioService;
    private final AuditoriaService auditoriaService;

    @Transactional
    public CompraDTO registrar(CompraRequest request) {
        Proveedor proveedor = proveedorRepository.findById(request.getProveedorId())
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado"));
        Usuario usuario = SecurityUtils.currentUsername()
                .flatMap(usuarioRepository::findByUsuario)
                .orElseThrow(() -> new BusinessException("No hay un usuario autenticado"));

        BigDecimal subtotal = BigDecimal.ZERO;
        List<DetalleCompra> detalles = new ArrayList<>();

        for (CompraRequest.ItemCompraRequest item : request.getItems()) {
            Producto producto = productoRepository.findById(item.getProductoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id " + item.getProductoId()));
            BigDecimal linea = item.getPrecioCompra().multiply(BigDecimal.valueOf(item.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(linea);
            detalles.add(DetalleCompra.builder()
                    .producto(producto)
                    .cantidad(item.getCantidad())
                    .precioCompra(item.getPrecioCompra())
                    .subtotal(linea)
                    .build());
        }

        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal impuesto = request.getImpuesto() == null
                ? BigDecimal.ZERO : request.getImpuesto().setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(impuesto);

        Compra compra = Compra.builder()
                .numeroCompra("TMP-" + UUID.randomUUID().toString().substring(0, 18))
                .proveedor(proveedor)
                .usuario(usuario)
                .subtotal(subtotal)
                .impuesto(impuesto)
                .total(total)
                .observacion(request.getObservacion())
                .fechaCompra(LocalDateTime.now())
                .build();
        detalles.forEach(compra::addDetalle);
        compraRepository.save(compra);

        compra.setNumeroCompra("C-" + String.format("%06d", compra.getId()));
        compraRepository.save(compra);

        for (DetalleCompra detalle : detalles) {
            inventarioService.registrar(detalle.getProducto(), TipoMovimiento.ENTRADA,
                    detalle.getCantidad(), "Compra " + compra.getNumeroCompra());
        }

        auditoriaService.registrar("REGISTRAR_COMPRA", "Compra", compra.getId(),
                "Compra " + compra.getNumeroCompra() + " por " + total);
        return CompraMapper.toDTO(compra);
    }

    @Transactional(readOnly = true)
    public List<CompraDTO> listar(LocalDateTime desde, LocalDateTime hasta) {
        List<Compra> compras = (desde != null && hasta != null)
                ? compraRepository.findByFechaCompraBetweenOrderByFechaCompraDesc(desde, hasta)
                : compraRepository.findAllByOrderByFechaCompraDesc();
        return compras.stream().map(CompraMapper::toDTO).toList();
    }
}
