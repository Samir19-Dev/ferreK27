package com.ferrek27.devolucion.repository;

import com.ferrek27.devolucion.entity.DetalleDevolucion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DetalleDevolucionRepository extends JpaRepository<DetalleDevolucion, Long> {

    boolean existsByProductoId(Long productoId);

    @Query("""
            select coalesce(sum(d.cantidad), 0)
            from DetalleDevolucion d
            where d.devolucion.venta.id = :ventaId and d.producto.id = :productoId
            """)
    Integer sumCantidadDevuelta(@Param("ventaId") Long ventaId, @Param("productoId") Long productoId);
}
