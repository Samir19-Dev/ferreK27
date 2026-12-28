package com.ferrek27.inventario.repository;

import com.ferrek27.inventario.entity.MovimientoInventario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {

    boolean existsByProductoId(Long productoId);

    @EntityGraph(attributePaths = {"producto", "usuario"})
    List<MovimientoInventario> findAllByOrderByFechaMovimientoDesc();

    @EntityGraph(attributePaths = {"producto", "usuario"})
    List<MovimientoInventario> findByProductoIdOrderByFechaMovimientoDesc(Long productoId);

    @EntityGraph(attributePaths = {"producto", "usuario"})
    List<MovimientoInventario> findByProductoIdOrderByFechaMovimientoAsc(Long productoId);
}
