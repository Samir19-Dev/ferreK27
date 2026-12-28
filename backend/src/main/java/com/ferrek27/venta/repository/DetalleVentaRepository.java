package com.ferrek27.venta.repository;

import com.ferrek27.venta.entity.DetalleVenta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DetalleVentaRepository extends JpaRepository<DetalleVenta, Long> {

    boolean existsByProductoId(Long productoId);

    List<DetalleVenta> findByVentaId(Long ventaId);

    @Query("""
            select d.producto.id, d.producto.nombre, d.producto.codigo,
                   sum(d.cantidad), sum(d.subtotal)
            from DetalleVenta d
            where d.venta.estado = com.ferrek27.venta.entity.EstadoVenta.COMPLETADA
            group by d.producto.id, d.producto.nombre, d.producto.codigo
            order by sum(d.cantidad) desc
            """)
    List<Object[]> productosMasVendidos();

    @Query("""
            select coalesce(sum((d.precioUnitario - d.producto.precioCompra) * d.cantidad), 0)
            from DetalleVenta d
            where d.venta.estado = com.ferrek27.venta.entity.EstadoVenta.COMPLETADA
            """)
    java.math.BigDecimal gananciaEstimada();
}
