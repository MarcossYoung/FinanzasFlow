package com.example.demo.repository;

import com.example.demo.model.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProveedorRepo extends JpaRepository<Proveedor, Long> {
    List<Proveedor> findByTenant_Id(Long tenantId);
    List<Proveedor> findByTenant_IdAndActivoTrue(Long tenantId);
    Optional<Proveedor> findByIdAndTenant_Id(Long id, Long tenantId);
}
