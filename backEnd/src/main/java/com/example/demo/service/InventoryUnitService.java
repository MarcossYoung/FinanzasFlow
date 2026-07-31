package com.example.demo.service;

import com.example.demo.config.TenantContext;
import com.example.demo.dto.InventarioResponse;
import com.example.demo.dto.InventoryUnitLookupResponse;
import com.example.demo.dto.InventoryUnitResponse;
import com.example.demo.dto.InventoryUnitSearchResult;
import com.example.demo.exceptions.ResourceNotFoundException;
import com.example.demo.model.Inventario;
import com.example.demo.model.InventoryUnit;
import com.example.demo.model.InventoryUnitStatus;
import com.example.demo.repository.InventarioRepo;
import com.example.demo.repository.InventoryUnitRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class InventoryUnitService {

    private static final Set<InventoryUnitStatus> ALLOWED_MANUAL_TRANSITIONS_TARGETS =
            Set.of(InventoryUnitStatus.IN_STOCK, InventoryUnitStatus.RETURNED, InventoryUnitStatus.DEFECTIVE);

    private final InventoryUnitRepo inventoryUnitRepo;
    private final InventarioRepo inventarioRepo;

    public InventoryUnitService(InventoryUnitRepo inventoryUnitRepo, InventarioRepo inventarioRepo) {
        this.inventoryUnitRepo = inventoryUnitRepo;
        this.inventarioRepo = inventarioRepo;
    }

    public List<InventoryUnitResponse> listUnits(Long inventarioId, InventoryUnitStatus statusFilter) {
        List<InventoryUnit> units = statusFilter != null
                ? inventoryUnitRepo.findByInventario_IdAndTenant_IdAndStatus(inventarioId, tenantId(), statusFilter)
                : inventoryUnitRepo.findByInventario_IdAndTenant_Id(inventarioId, tenantId());
        return units.stream().map(InventoryUnitResponse::from).toList();
    }

    @Transactional
    public InventarioResponse registerUnits(Long inventarioId, List<String> serials) {
        Inventario item = findOwnedInventario(inventarioId);
        if (!Boolean.TRUE.equals(item.getSerialTracked())) {
            throw new IllegalArgumentException("Este producto no tiene seguimiento por serie habilitado");
        }
        if (serials == null || serials.isEmpty()) {
            throw new IllegalArgumentException("Debe indicar al menos un numero de serie/IMEI");
        }

        Set<String> normalized = new LinkedHashSet<>();
        for (String raw : serials) {
            if (raw == null || raw.isBlank()) continue;
            normalized.add(raw.trim());
        }
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Debe indicar al menos un numero de serie/IMEI");
        }

        List<InventoryUnit> existing = inventoryUnitRepo.findByTenant_IdAndSerialIgnoreCaseIn(tenantId(), List.copyOf(normalized));
        if (!existing.isEmpty()) {
            String duplicates = existing.stream().map(InventoryUnit::getSerial).distinct().reduce((a, b) -> a + ", " + b).orElse("");
            throw new IllegalArgumentException("Ya existen unidades registradas con el/los serie: " + duplicates);
        }

        LocalDateTime now = LocalDateTime.now();
        for (String serial : normalized) {
            InventoryUnit unit = new InventoryUnit();
            unit.setTenant(item.getTenant());
            unit.setInventario(item);
            unit.setSerial(serial);
            unit.setStatus(InventoryUnitStatus.IN_STOCK);
            unit.setCreatedAt(now);
            inventoryUnitRepo.save(unit);
        }

        refreshDerivedCantidad(item);
        return InventarioResponse.from(item);
    }

    @Transactional
    public InventoryUnitResponse updateUnitStatus(Long unitId, InventoryUnitStatus newStatus) {
        InventoryUnit unit = inventoryUnitRepo.findByIdAndTenant_Id(unitId, tenantId())
                .orElseThrow(() -> new RuntimeException("Inventory unit not found: " + unitId));
        if (newStatus == null || !ALLOWED_MANUAL_TRANSITIONS_TARGETS.contains(newStatus)) {
            throw new IllegalArgumentException("Estado invalido");
        }
        if (unit.getStatus() == InventoryUnitStatus.SOLD || newStatus == InventoryUnitStatus.SOLD) {
            throw new IllegalArgumentException("El estado 'vendido' solo se gestiona a traves de la facturacion");
        }
        unit.setStatus(newStatus);
        InventoryUnit saved = inventoryUnitRepo.save(unit);
        refreshDerivedCantidad(saved.getInventario());
        return InventoryUnitResponse.from(saved);
    }

    public InventoryUnitLookupResponse findBySerial(String serial) throws ResourceNotFoundException {
        InventoryUnit unit = inventoryUnitRepo.findBySerialIgnoreCaseAndTenant_Id(serial, tenantId())
                .orElseThrow(() -> new ResourceNotFoundException("No se encontro ninguna unidad con ese numero de serie/IMEI"));
        return InventoryUnitLookupResponse.from(unit);
    }

    public List<InventoryUnitSearchResult> search(String q) {
        if (q == null || q.isBlank()) return List.of();
        return inventoryUnitRepo.findByTenant_IdAndSerialContainingIgnoreCase(tenantId(), q.trim()).stream()
                .map(InventoryUnitSearchResult::from)
                .toList();
    }

    @Transactional
    public void refreshDerivedCantidad(Inventario item) {
        long inStock = inventoryUnitRepo.countByInventario_IdAndTenant_IdAndStatus(item.getId(), tenantId(), InventoryUnitStatus.IN_STOCK);
        item.setCantidad(BigDecimal.valueOf(inStock));
        inventarioRepo.save(item);
    }

    private Inventario findOwnedInventario(Long id) {
        return inventarioRepo.findByIdAndTenant_Id(id, tenantId())
                .orElseThrow(() -> new RuntimeException("Inventario item not found: " + id));
    }

    private Long tenantId() {
        Long tenantId = TenantContext.get();
        if (tenantId != null) return tenantId;
        throw new RuntimeException("Tenant not available");
    }
}
