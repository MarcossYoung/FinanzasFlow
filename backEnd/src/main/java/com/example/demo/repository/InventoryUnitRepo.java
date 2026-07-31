package com.example.demo.repository;

import com.example.demo.model.InventoryUnit;
import com.example.demo.model.InventoryUnitStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryUnitRepo extends JpaRepository<InventoryUnit, Long> {
    List<InventoryUnit> findByInventario_IdAndTenant_Id(Long inventarioId, Long tenantId);

    List<InventoryUnit> findByInventario_IdAndTenant_IdAndStatus(Long inventarioId, Long tenantId, InventoryUnitStatus status);

    long countByInventario_IdAndTenant_IdAndStatus(Long inventarioId, Long tenantId, InventoryUnitStatus status);

    Optional<InventoryUnit> findBySerialIgnoreCaseAndTenant_Id(String serial, Long tenantId);

    List<InventoryUnit> findByTenant_IdAndSerialContainingIgnoreCase(Long tenantId, String q);

    List<InventoryUnit> findByIdInAndTenant_Id(List<Long> ids, Long tenantId);

    Optional<InventoryUnit> findByIdAndTenant_Id(Long id, Long tenantId);

    List<InventoryUnit> findByTenant_IdAndSerialIgnoreCaseIn(Long tenantId, List<String> serials);

    List<InventoryUnit> findByInvoiceLineItem_IdIn(List<Long> lineItemIds);
}
