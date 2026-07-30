package com.example.demo.repository;

import com.example.demo.model.Inventario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventarioRepo extends JpaRepository<Inventario, Long> {
    List<Inventario> findByTenant_Id(Long tenantId);
    List<Inventario> findByTenant_IdAndActivoTrue(Long tenantId);
    Optional<Inventario> findByIdAndTenant_Id(Long id, Long tenantId);
}
