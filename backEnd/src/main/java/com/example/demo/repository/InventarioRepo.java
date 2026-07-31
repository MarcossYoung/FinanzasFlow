package com.example.demo.repository;

import com.example.demo.model.Inventario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventarioRepo extends JpaRepository<Inventario, Long> {
    List<Inventario> findByTenant_Id(Long tenantId);
    List<Inventario> findByTenant_IdAndActivoTrue(Long tenantId);
    Optional<Inventario> findByIdAndTenant_Id(Long id, Long tenantId);

    @Query("SELECT i FROM Inventario i WHERE i.tenant.id = :tenantId AND i.activo = true " +
           "AND (LOWER(i.nombre) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(i.sku) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY i.nombre")
    List<Inventario> searchActiveByTenant(@Param("tenantId") Long tenantId, @Param("q") String q);
}
