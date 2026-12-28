package com.ferrek27.compra.repository;

import com.ferrek27.compra.entity.DetalleCompra;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetalleCompraRepository extends JpaRepository<DetalleCompra, Long> {

    boolean existsByProductoId(Long productoId);
}
