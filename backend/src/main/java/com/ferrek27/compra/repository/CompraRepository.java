package com.ferrek27.compra.repository;

import com.ferrek27.compra.entity.Compra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    List<Compra> findAllByOrderByFechaCompraDesc();

    List<Compra> findByFechaCompraBetweenOrderByFechaCompraDesc(LocalDateTime desde, LocalDateTime hasta);

    @Query("""
            select c.proveedor.id, c.proveedor.nombre, count(c.id), coalesce(sum(c.total), 0)
            from Compra c
            group by c.proveedor.id, c.proveedor.nombre
            order by coalesce(sum(c.total), 0) desc
            """)
    List<Object[]> comprasPorProveedor();
}
