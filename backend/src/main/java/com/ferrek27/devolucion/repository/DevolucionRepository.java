package com.ferrek27.devolucion.repository;

import com.ferrek27.devolucion.entity.Devolucion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {
    List<Devolucion> findAllByOrderByFechaDesc();
}
