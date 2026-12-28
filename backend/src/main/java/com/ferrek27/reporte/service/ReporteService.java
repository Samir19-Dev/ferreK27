package com.ferrek27.reporte.service;

import com.ferrek27.compra.entity.Compra;
import com.ferrek27.compra.repository.CompraRepository;
import com.ferrek27.producto.entity.Producto;
import com.ferrek27.producto.repository.ProductoRepository;
import com.ferrek27.venta.entity.DetalleVenta;
import com.ferrek27.venta.entity.EstadoVenta;
import com.ferrek27.venta.entity.Venta;
import com.ferrek27.venta.repository.DetalleVentaRepository;
import com.ferrek27.venta.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReporteService {

    private final VentaRepository ventaRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final CompraRepository compraRepository;
    private final ProductoRepository productoRepository;

    @Value("${app.zona-horaria:America/Bogota}")
    private String zonaHoraria;

    public record Rango(LocalDateTime desde, LocalDateTime hasta) {
    }

    /**
     * Convierte un instante almacenado en UTC a la fecha del negocio. Asi una
     * venta registrada a las 21:00 en Bogota (02:00 UTC del dia siguiente)
     * cuenta en el dia correcto.
     */
    private LocalDate fechaNegocio(LocalDateTime fechaUtc) {
        if (fechaUtc == null) {
            return null;
        }
        return fechaUtc.atZone(ZoneOffset.UTC)
                .withZoneSameInstant(ZoneId.of(zonaHoraria))
                .toLocalDate();
    }

    public Rango rango(LocalDateTime desde, LocalDateTime hasta) {
        LocalDateTime fin = hasta != null ? hasta : LocalDateTime.now();
        LocalDateTime inicio = desde != null ? desde : fin.minusDays(30).toLocalDate().atStartOfDay();
        return new Rango(inicio, fin);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> resumen(LocalDateTime desde, LocalDateTime hasta) {
        Rango r = rango(desde, hasta);
        List<Venta> ventas = ventaRepository.findByFechaVentaBetweenOrderByFechaVentaDesc(r.desde(), r.hasta())
                .stream().filter(v -> v.getEstado() == EstadoVenta.COMPLETADA).toList();
        List<Compra> compras = compraRepository.findByFechaCompraBetweenOrderByFechaCompraDesc(r.desde(), r.hasta());

        BigDecimal totalVentas = ventas.stream().map(Venta::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCompras = compras.stream().map(Compra::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ganancia = BigDecimal.ZERO;
        int unidades = 0;
        for (Venta venta : ventas) {
            for (DetalleVenta d : venta.getDetalles()) {
                BigDecimal costo = d.getProducto().getPrecioCompra() == null
                        ? BigDecimal.ZERO : d.getProducto().getPrecioCompra();
                ganancia = ganancia.add(d.getPrecioUnitario().subtract(costo)
                        .multiply(BigDecimal.valueOf(d.getCantidad())));
                unidades += d.getCantidad();
            }
        }

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("desde", r.desde());
        map.put("hasta", r.hasta());
        map.put("cantidadVentas", ventas.size());
        map.put("totalVentas", scale(totalVentas));
        map.put("totalCompras", scale(totalCompras));
        map.put("gananciaEstimada", scale(ganancia));
        map.put("ticketPromedio", ventas.isEmpty() ? BigDecimal.ZERO
                : totalVentas.divide(BigDecimal.valueOf(ventas.size()), 2, RoundingMode.HALF_UP));
        map.put("unidadesVendidas", unidades);
        map.put("productosStockBajo", productoRepository.findStockBajo().size());
        map.put("productosAgotados", productoRepository.findAgotados().size());
        return map;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> ventasPorDia(LocalDateTime desde, LocalDateTime hasta) {
        Rango r = rango(desde, hasta);
        Map<LocalDate, List<Venta>> porDia = new TreeMap<>();
        for (Venta v : ventaRepository.findByFechaVentaBetweenOrderByFechaVentaDesc(r.desde(), r.hasta())) {
            if (v.getEstado() != EstadoVenta.COMPLETADA) {
                continue;
            }
            porDia.computeIfAbsent(fechaNegocio(v.getFechaVenta()), k -> new ArrayList<>()).add(v);
        }
        List<Map<String, Object>> resultado = new ArrayList<>();
        porDia.forEach((fecha, ventas) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("fecha", fecha);
            map.put("cantidad", ventas.size());
            map.put("total", scale(ventas.stream().map(Venta::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)));
            resultado.add(map);
        });
        Collections.reverse(resultado);
        return resultado;
    }

    /**
     * Ventas agrupadas por mes. Si no se envia rango se devuelven los ultimos
     * 12 meses, incluyendo los meses sin ventas para que la grafica sea continua.
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> ventasPorMes(LocalDateTime desde, LocalDateTime hasta) {
        ZoneId zona = ZoneId.of(zonaHoraria);
        LocalDateTime fin = hasta != null ? hasta : LocalDateTime.now();
        // Primer dia del mes, 11 meses atras, en la zona del negocio y
        // convertido al instante UTC que usa el almacenamiento.
        LocalDateTime inicio = desde != null ? desde
                : YearMonth.from(fechaNegocio(fin)).minusMonths(11).atDay(1)
                        .atStartOfDay(zona).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();

        Map<YearMonth, List<Venta>> porMes = new TreeMap<>();
        for (Venta v : ventaRepository.findByFechaVentaBetweenOrderByFechaVentaDesc(inicio, fin)) {
            if (v.getEstado() != EstadoVenta.COMPLETADA) {
                continue;
            }
            porMes.computeIfAbsent(YearMonth.from(fechaNegocio(v.getFechaVenta())), k -> new ArrayList<>()).add(v);
        }

        YearMonth primero = YearMonth.from(fechaNegocio(inicio));
        YearMonth ultimo = YearMonth.from(fechaNegocio(fin));
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (YearMonth mes = primero; !mes.isAfter(ultimo); mes = mes.plusMonths(1)) {
            List<Venta> ventas = porMes.getOrDefault(mes, List.of());
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("periodo", mes.toString());
            map.put("cantidad", (long) ventas.size());
            map.put("total", scale(ventas.stream().map(Venta::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)));
            resultado.add(map);
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> productosMasVendidos() {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Object[] fila : detalleVentaRepository.productosMasVendidos()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("productoId", fila[0]);
            map.put("nombre", fila[1]);
            map.put("codigo", fila[2]);
            map.put("cantidad", ((Number) fila[3]).longValue());
            map.put("total", scale((BigDecimal) fila[4]));
            lista.add(map);
        }
        return lista;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> ventasPorEmpleado(LocalDateTime desde, LocalDateTime hasta) {
        Rango r = rango(desde, hasta);
        Map<String, Map<String, Object>> agrupado = new LinkedHashMap<>();
        for (Venta v : ventaRepository.findByFechaVentaBetweenOrderByFechaVentaDesc(r.desde(), r.hasta())) {
            if (v.getEstado() != EstadoVenta.COMPLETADA) {
                continue;
            }
            String nombre = v.getUsuario().getNombre();
            Map<String, Object> actual = agrupado.computeIfAbsent(nombre, k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("empleado", k);
                m.put("cantidad", 0L);
                m.put("total", BigDecimal.ZERO);
                return m;
            });
            actual.put("cantidad", ((Long) actual.get("cantidad")) + 1);
            actual.put("total", ((BigDecimal) actual.get("total")).add(v.getTotal()));
        }
        return agrupado.values().stream()
                .peek(m -> m.put("total", scale((BigDecimal) m.get("total"))))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> inventario() {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Producto p : productoRepository.findAllByOrderByNombreAsc()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("codigo", p.getCodigo());
            map.put("nombre", p.getNombre());
            map.put("categoria", p.getCategoria() != null ? p.getCategoria().getNombre() : "");
            map.put("marca", p.getMarca() == null ? "" : p.getMarca());
            map.put("stock", p.getStock());
            map.put("stockMinimo", p.getStockMinimo());
            map.put("precioCompra", p.getPrecioCompra());
            map.put("precioVenta", p.getPrecioVenta());
            map.put("valorInventario", scale(p.getPrecioCompra().multiply(BigDecimal.valueOf(p.getStock()))));
            map.put("estado", Boolean.TRUE.equals(p.getEstado()) ? "ACTIVO" : "INACTIVO");
            lista.add(map);
        }
        return lista;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> stockBajo() {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Producto p : productoRepository.findStockBajo()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("codigo", p.getCodigo());
            map.put("nombre", p.getNombre());
            map.put("stock", p.getStock());
            map.put("stockMinimo", p.getStockMinimo());
            map.put("precioVenta", p.getPrecioVenta());
            lista.add(map);
        }
        return lista;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> comprasPorProveedor() {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Object[] fila : compraRepository.comprasPorProveedor()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("proveedor", fila[1]);
            map.put("compras", ((Number) fila[2]).longValue());
            map.put("total", scale((BigDecimal) fila[3]));
            lista.add(map);
        }
        return lista;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ganancias(LocalDateTime desde, LocalDateTime hasta) {
        Rango r = rango(desde, hasta);
        BigDecimal ganancia = BigDecimal.ZERO;
        BigDecimal ventas = BigDecimal.ZERO;
        for (Venta v : ventaRepository.findByFechaVentaBetweenOrderByFechaVentaDesc(r.desde(), r.hasta())) {
            if (v.getEstado() != EstadoVenta.COMPLETADA) {
                continue;
            }
            ventas = ventas.add(v.getTotal());
            for (DetalleVenta d : v.getDetalles()) {
                BigDecimal costo = d.getProducto().getPrecioCompra() == null
                        ? BigDecimal.ZERO : d.getProducto().getPrecioCompra();
                ganancia = ganancia.add(d.getPrecioUnitario().subtract(costo)
                        .multiply(BigDecimal.valueOf(d.getCantidad())));
            }
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("desde", r.desde());
        map.put("hasta", r.hasta());
        map.put("totalVentas", scale(ventas));
        map.put("gananciaEstimada", scale(ganancia));
        map.put("margen", ventas.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO
                : scale(ganancia.multiply(BigDecimal.valueOf(100)).divide(ventas, 2, RoundingMode.HALF_UP)));
        return map;
    }

    private BigDecimal scale(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor.setScale(2, RoundingMode.HALF_UP);
    }
}
