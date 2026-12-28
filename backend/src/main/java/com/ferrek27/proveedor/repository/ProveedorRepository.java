package com.ferrek27.proveedor.repository;

import com.ferrek27.proveedor.entity.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {
    Optional<Proveedor> findByNit(String nit);

    List<Proveedor> findAllByOrderByNombreAsc();

    List<Proveedor> findByEstadoTrueOrderByNombreAsc();
}
