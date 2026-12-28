package com.ferrek27.producto.service;

import com.ferrek27.auditoria.service.AuditoriaService;
import com.ferrek27.categoria.entity.Categoria;
import com.ferrek27.categoria.repository.CategoriaRepository;
import com.ferrek27.compra.repository.DetalleCompraRepository;
import com.ferrek27.devolucion.repository.DetalleDevolucionRepository;
import com.ferrek27.exception.BusinessException;
import com.ferrek27.exception.ResourceNotFoundException;
import com.ferrek27.inventario.repository.MovimientoInventarioRepository;
import com.ferrek27.producto.dto.ProductoDTO;
import com.ferrek27.producto.dto.ProductoRequest;
import com.ferrek27.producto.entity.Producto;
import com.ferrek27.producto.mapper.ProductoMapper;
import com.ferrek27.producto.repository.ProductoRepository;
import com.ferrek27.proveedor.entity.Proveedor;
import com.ferrek27.proveedor.repository.ProveedorRepository;
import com.ferrek27.security.SecurityUtils;
import com.ferrek27.venta.repository.DetalleVentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProveedorRepository proveedorRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final DetalleCompraRepository detalleCompraRepository;
    private final DetalleDevolucionRepository detalleDevolucionRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public List<ProductoDTO> listar(String texto, Long categoriaId, Boolean estado, boolean stockBajo) {
        return productoRepository.buscar(texto, categoriaId, estado, stockBajo)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoDTO> buscar(String texto) {
        return listar(texto, null, null, false);
    }

    @Transactional(readOnly = true)
    public List<ProductoDTO> stockBajo() {
        return productoRepository.findStockBajo().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoDTO> agotados() {
        return productoRepository.findAgotados().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ProductoDTO obtener(Long id) {
        return toDto(buscarEntidad(id));
    }

    @Transactional
    public ProductoDTO crear(ProductoRequest request) {
        validarCodigos(request.getCodigo(), request.getCodigoBarras(), null);

        Producto producto = Producto.builder()
                .codigo(request.getCodigo().trim())
                .codigoBarras(normalizar(request.getCodigoBarras()))
                .nombre(request.getNombre())
                .descripcion(request.getDescripcion())
                .categoria(resolverCategoria(request.getCategoriaId()))
                .proveedor(resolverProveedor(request.getProveedorId()))
                .marca(request.getMarca())
                .unidadMedida(request.getUnidadMedida() == null || request.getUnidadMedida().isBlank()
                        ? "UNIDAD" : request.getUnidadMedida())
                .precioCompra(request.getPrecioCompra())
                .precioVenta(request.getPrecioVenta())
                .stock(request.getStock())
                .stockMinimo(request.getStockMinimo())
                .impuesto(request.getImpuesto() == null ? BigDecimal.ZERO : request.getImpuesto())
                .imagen(request.getImagen())
                .estado(request.getEstado() == null || request.getEstado())
                .build();

        productoRepository.save(producto);
        auditoriaService.registrar("CREAR", "Producto", producto.getId(), "Producto: " + producto.getNombre());
        return toDto(producto);
    }

    @Transactional
    public ProductoDTO actualizar(Long id, ProductoRequest request) {
        Producto producto = buscarEntidad(id);
        validarCodigos(request.getCodigo(), request.getCodigoBarras(), id);

        if (!Objects.equals(request.getStock(), producto.getStock())) {
            throw new BusinessException(
                    "El stock no se modifica desde la edicion del producto. Use un ajuste de inventario para mantener el kardex.");
        }

        producto.setCodigo(request.getCodigo().trim());
        producto.setCodigoBarras(normalizar(request.getCodigoBarras()));
        producto.setNombre(request.getNombre());
        producto.setDescripcion(request.getDescripcion());
        producto.setCategoria(resolverCategoria(request.getCategoriaId()));
        producto.setProveedor(resolverProveedor(request.getProveedorId()));
        producto.setMarca(request.getMarca());
        producto.setUnidadMedida(request.getUnidadMedida() == null || request.getUnidadMedida().isBlank()
                ? "UNIDAD" : request.getUnidadMedida());
        producto.setPrecioCompra(request.getPrecioCompra());
        producto.setPrecioVenta(request.getPrecioVenta());
        producto.setStockMinimo(request.getStockMinimo());
        producto.setImpuesto(request.getImpuesto() == null ? BigDecimal.ZERO : request.getImpuesto());
        producto.setImagen(request.getImagen());
        if (request.getEstado() != null) {
            producto.setEstado(request.getEstado());
        }

        productoRepository.save(producto);
        auditoriaService.registrar("ACTUALIZAR", "Producto", producto.getId(), "Producto: " + producto.getNombre());
        return toDto(producto);
    }

    @Transactional
    public ProductoDTO cambiarEstado(Long id, boolean estado) {
        Producto producto = buscarEntidad(id);
        producto.setEstado(estado);
        productoRepository.save(producto);
        auditoriaService.registrar(estado ? "ACTIVAR" : "DESACTIVAR", "Producto", id, "Producto: " + producto.getNombre());
        return toDto(producto);
    }

    @Transactional
    public void eliminar(Long id) {
        Producto producto = buscarEntidad(id);
        boolean tieneHistorial = detalleVentaRepository.existsByProductoId(id)
                || detalleCompraRepository.existsByProductoId(id)
                || detalleDevolucionRepository.existsByProductoId(id)
                || movimientoInventarioRepository.existsByProductoId(id);
        if (tieneHistorial) {
            producto.setEstado(false);
            productoRepository.save(producto);
            auditoriaService.registrar("DESACTIVAR", "Producto", id,
                    "Producto con historial (ventas, compras, devoluciones o inventario), se desactivo en lugar de eliminar: "
                            + producto.getNombre());
        } else {
            productoRepository.delete(producto);
            auditoriaService.registrar("ELIMINAR", "Producto", id, "Producto eliminado: " + producto.getNombre());
        }
    }

    public Producto buscarEntidad(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id " + id));
    }

    private ProductoDTO toDto(Producto producto) {
        ProductoDTO dto = ProductoMapper.toDTO(producto);
        if (dto != null && !SecurityUtils.hasRole("ADMIN")) {
            dto.setPrecioCompra(null);
        }
        return dto;
    }

    private void validarCodigos(String codigo, String codigoBarras, Long idActual) {
        productoRepository.findByCodigo(codigo.trim())
                .filter(p -> !p.getId().equals(idActual))
                .ifPresent(p -> {
                    throw new BusinessException("Ya existe un producto con ese codigo interno");
                });
        String barras = normalizar(codigoBarras);
        if (barras != null) {
            productoRepository.findByCodigoBarras(barras)
                    .filter(p -> !p.getId().equals(idActual))
                    .ifPresent(p -> {
                        throw new BusinessException("Ya existe un producto con ese codigo de barras");
                    });
        }
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private Categoria resolverCategoria(Long id) {
        if (id == null) {
            return null;
        }
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria no encontrada con id " + id));
    }

    private Proveedor resolverProveedor(Long id) {
        if (id == null) {
            return null;
        }
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado con id " + id));
    }
}
