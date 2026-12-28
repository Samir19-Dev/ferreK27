package com.ferrek27.venta.repository;

import com.ferrek27.venta.entity.EstadoVenta;
import com.ferrek27.venta.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    boolean existsByNumeroVenta(String numeroVenta);

    List<Venta> findAllByOrderByFechaVentaDesc();

    List<Venta> findByUsuarioIdOrderByFechaVentaDesc(Long usuarioId);

    List<Venta> findByFechaVentaBetweenOrderByFechaVentaDesc(LocalDateTime desde, LocalDateTime hasta);

    List<Venta> findByUsuarioIdAndFechaVentaBetweenOrderByFechaVentaDesc(Long usuarioId, LocalDateTime desde, LocalDateTime hasta);

    long countByEstado(EstadoVenta estado);

    @Query("select coalesce(sum(v.total), 0) from Venta v where v.estado = :estado")
    BigDecimal sumTotalByEstado(@Param("estado") EstadoVenta estado);

    @Query("select coalesce(sum(v.total), 0) from Venta v where v.estado = :estado and v.fechaVenta between :desde and :hasta")
    BigDecimal sumTotalByEstadoAndRango(@Param("estado") EstadoVenta estado,
                                        @Param("desde") LocalDateTime desde,
                                        @Param("hasta") LocalDateTime hasta);
}
