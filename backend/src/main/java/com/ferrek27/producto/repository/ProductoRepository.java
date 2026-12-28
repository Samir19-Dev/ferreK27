package com.ferrek27.producto.repository;

import com.ferrek27.producto.entity.Producto;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    Optional<Producto> findByCodigo(String codigo);

    Optional<Producto> findByCodigoBarras(String codigoBarras);

    @EntityGraph(attributePaths = {"categoria", "proveedor"})
    List<Producto> findAllByOrderByNombreAsc();

    @EntityGraph(attributePaths = {"categoria", "proveedor"})
    List<Producto> findByEstadoTrueOrderByNombreAsc();

    @EntityGraph(attributePaths = {"categoria", "proveedor"})
    @Query("""
            select p from Producto p
            where (:texto is null or :texto = '' or
                   lower(p.nombre) like lower(concat('%', :texto, '%')) or
                   lower(p.codigo) like lower(concat('%', :texto, '%')) or
                   lower(coalesce(p.codigoBarras, '')) like lower(concat('%', :texto, '%')) or
                   lower(coalesce(p.marca, '')) like lower(concat('%', :texto, '%')))
              and (:categoriaId is null or p.categoria.id = :categoriaId)
              and (:estado is null or p.estado = :estado)
              and (:soloStockBajo = false or p.stock <= p.stockMinimo)
            order by p.nombre asc
            """)
    List<Producto> buscar(@Param("texto") String texto,
                          @Param("categoriaId") Long categoriaId,
                          @Param("estado") Boolean estado,
                          @Param("soloStockBajo") boolean soloStockBajo);

    @EntityGraph(attributePaths = {"categoria", "proveedor"})
    @Query("select p from Producto p where p.stock <= p.stockMinimo order by p.nombre asc")
    List<Producto> findStockBajo();

    @EntityGraph(attributePaths = {"categoria", "proveedor"})
    @Query("select p from Producto p where p.stock = 0 order by p.nombre asc")
    List<Producto> findAgotados();

    long countByStockLessThanEqual(Integer stock);
}
