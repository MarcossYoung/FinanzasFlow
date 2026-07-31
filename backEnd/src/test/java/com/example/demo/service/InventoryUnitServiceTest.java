package com.example.demo.service;

import com.example.demo.config.TenantContext;
import com.example.demo.exceptions.ResourceNotFoundException;
import com.example.demo.model.Inventario;
import com.example.demo.model.InventoryUnit;
import com.example.demo.model.InventoryUnitStatus;
import com.example.demo.model.Tenant;
import com.example.demo.repository.InventarioRepo;
import com.example.demo.repository.InventoryUnitRepo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryUnitServiceTest {
    private static final Long TENANT_ID = 1L;

    private final InventoryUnitRepo inventoryUnitRepo = mock(InventoryUnitRepo.class);
    private final InventarioRepo inventarioRepo = mock(InventarioRepo.class);
    private final InventoryUnitService service = new InventoryUnitService(inventoryUnitRepo, inventarioRepo);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    private Inventario product(Long id, boolean serialTracked) {
        Tenant tenant = new Tenant();
        tenant.setId(TENANT_ID);
        Inventario item = new Inventario();
        item.setId(id);
        item.setNombre("iPhone 15");
        item.setSerialTracked(serialTracked);
        item.setTenant(tenant);
        item.setCantidad(BigDecimal.ZERO);
        return item;
    }

    @Test
    void registerUnitsHappyPathCreatesInStockUnitsAndRefreshesCantidad() {
        TenantContext.set(TENANT_ID);
        Inventario item = product(1L, true);
        when(inventarioRepo.findByIdAndTenant_Id(1L, TENANT_ID)).thenReturn(Optional.of(item));
        when(inventoryUnitRepo.findByTenant_IdAndSerialIgnoreCaseIn(eq(TENANT_ID), any())).thenReturn(List.of());
        when(inventoryUnitRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(inventoryUnitRepo.countByInventario_IdAndTenant_IdAndStatus(1L, TENANT_ID, InventoryUnitStatus.IN_STOCK))
                .thenReturn(2L);
        when(inventarioRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.registerUnits(1L, List.of("IMEI-1", "IMEI-2"));

        verify(inventoryUnitRepo, times(2)).save(any());
        assertEquals(0, BigDecimal.valueOf(2).compareTo(item.getCantidad()));
    }

    @Test
    void registerUnitsRejectsDuplicateSerial() {
        TenantContext.set(TENANT_ID);
        Inventario item = product(1L, true);
        when(inventarioRepo.findByIdAndTenant_Id(1L, TENANT_ID)).thenReturn(Optional.of(item));
        InventoryUnit existing = new InventoryUnit();
        existing.setSerial("IMEI-1");
        when(inventoryUnitRepo.findByTenant_IdAndSerialIgnoreCaseIn(eq(TENANT_ID), any())).thenReturn(List.of(existing));

        assertThrows(IllegalArgumentException.class, () -> service.registerUnits(1L, List.of("IMEI-1")));
    }

    @Test
    void registerUnitsRejectsNonSerialTrackedProduct() {
        TenantContext.set(TENANT_ID);
        Inventario item = product(2L, false);
        when(inventarioRepo.findByIdAndTenant_Id(2L, TENANT_ID)).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class, () -> service.registerUnits(2L, List.of("IMEI-9")));
    }

    @Test
    void updateUnitStatusRejectsSoldTransitions() {
        TenantContext.set(TENANT_ID);
        InventoryUnit unit = new InventoryUnit();
        unit.setId(10L);
        unit.setStatus(InventoryUnitStatus.IN_STOCK);
        when(inventoryUnitRepo.findByIdAndTenant_Id(10L, TENANT_ID)).thenReturn(Optional.of(unit));

        assertThrows(IllegalArgumentException.class, () -> service.updateUnitStatus(10L, InventoryUnitStatus.SOLD));
    }

    @Test
    void updateUnitStatusRejectsTransitioningAwayFromSold() {
        TenantContext.set(TENANT_ID);
        InventoryUnit unit = new InventoryUnit();
        unit.setId(13L);
        unit.setStatus(InventoryUnitStatus.SOLD);
        when(inventoryUnitRepo.findByIdAndTenant_Id(13L, TENANT_ID)).thenReturn(Optional.of(unit));

        assertThrows(IllegalArgumentException.class, () -> service.updateUnitStatus(13L, InventoryUnitStatus.IN_STOCK));
    }

    @Test
    void updateUnitStatusAllowsReturnedTransitionAndRefreshesCantidad() {
        TenantContext.set(TENANT_ID);
        Inventario item = product(1L, true);
        InventoryUnit unit = new InventoryUnit();
        unit.setId(11L);
        unit.setStatus(InventoryUnitStatus.IN_STOCK);
        unit.setInventario(item);
        when(inventoryUnitRepo.findByIdAndTenant_Id(11L, TENANT_ID)).thenReturn(Optional.of(unit));
        when(inventoryUnitRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(inventoryUnitRepo.countByInventario_IdAndTenant_IdAndStatus(1L, TENANT_ID, InventoryUnitStatus.IN_STOCK))
                .thenReturn(0L);
        when(inventarioRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.updateUnitStatus(11L, InventoryUnitStatus.RETURNED);

        assertEquals(InventoryUnitStatus.RETURNED, unit.getStatus());
    }

    @Test
    void findBySerialThrowsWhenNotFoundForCurrentTenant() {
        TenantContext.set(TENANT_ID);
        when(inventoryUnitRepo.findBySerialIgnoreCaseAndTenant_Id("IMEI-1", TENANT_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.findBySerial("IMEI-1"));
    }

    @Test
    void findBySerialReturnsLookupDataWhenFound() throws ResourceNotFoundException {
        TenantContext.set(TENANT_ID);
        Inventario item = product(1L, true);
        InventoryUnit unit = new InventoryUnit();
        unit.setId(12L);
        unit.setSerial("IMEI-1");
        unit.setStatus(InventoryUnitStatus.IN_STOCK);
        unit.setInventario(item);
        when(inventoryUnitRepo.findBySerialIgnoreCaseAndTenant_Id("IMEI-1", TENANT_ID)).thenReturn(Optional.of(unit));

        var result = service.findBySerial("IMEI-1");

        assertEquals("IMEI-1", result.serial());
        assertEquals(1L, result.inventarioId());
    }
}
