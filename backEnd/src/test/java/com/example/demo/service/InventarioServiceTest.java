package com.example.demo.service;

import com.example.demo.config.TenantContext;
import com.example.demo.dto.AjustarStockRequest;
import com.example.demo.dto.InventarioCreateRequest;
import com.example.demo.model.Inventario;
import com.example.demo.model.Tenant;
import com.example.demo.repository.InventarioRepo;
import com.example.demo.repository.ProveedorRepo;
import com.example.demo.repository.TenantRepo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InventarioServiceTest {
    private static final Long TENANT_ID = 1L;

    private final InventarioRepo inventarioRepo = mock(InventarioRepo.class);
    private final TenantRepo tenantRepo = mock(TenantRepo.class);
    private final ProveedorRepo proveedorRepo = mock(ProveedorRepo.class);
    private final InventarioService service = new InventarioService(inventarioRepo, tenantRepo, proveedorRepo);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void ajustarStockRejectsSerialTrackedProduct() {
        TenantContext.set(TENANT_ID);
        Inventario item = new Inventario();
        item.setId(5L);
        item.setSerialTracked(true);
        item.setCantidad(BigDecimal.ZERO);
        when(inventarioRepo.findByIdAndTenant_Id(5L, TENANT_ID)).thenReturn(Optional.of(item));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.ajustarStock(5L, new AjustarStockRequest(BigDecimal.TEN, "reponer")));
        assertTrue(ex.getMessage().contains("seguimiento por serie"));
    }

    @Test
    void ajustarStockAllowsNonSerialTrackedProduct() {
        TenantContext.set(TENANT_ID);
        Inventario item = new Inventario();
        item.setId(6L);
        item.setSerialTracked(false);
        item.setCantidad(BigDecimal.valueOf(3));
        when(inventarioRepo.findByIdAndTenant_Id(6L, TENANT_ID)).thenReturn(Optional.of(item));
        when(inventarioRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.ajustarStock(6L, new AjustarStockRequest(BigDecimal.valueOf(2), "reponer"));

        assertEquals(0, BigDecimal.valueOf(5).compareTo(item.getCantidad()));
    }

    @Test
    void togglingSerialTrackedOnWithExistingStockThrows() {
        TenantContext.set(TENANT_ID);
        Inventario item = new Inventario();
        item.setId(7L);
        item.setSerialTracked(false);
        item.setCantidad(BigDecimal.valueOf(4));
        when(inventarioRepo.findByIdAndTenant_Id(7L, TENANT_ID)).thenReturn(Optional.of(item));

        InventarioCreateRequest req = new InventarioCreateRequest(
                "iPhone 15", null, "SKU1", BigDecimal.TEN, BigDecimal.valueOf(1500), null, null, null, true);

        assertThrows(IllegalArgumentException.class, () -> service.update(7L, req));
    }

    @Test
    void togglingSerialTrackedOnWithZeroStockSucceeds() {
        TenantContext.set(TENANT_ID);
        Inventario item = new Inventario();
        item.setId(8L);
        item.setSerialTracked(false);
        item.setCantidad(BigDecimal.ZERO);
        when(inventarioRepo.findByIdAndTenant_Id(8L, TENANT_ID)).thenReturn(Optional.of(item));
        when(inventarioRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InventarioCreateRequest req = new InventarioCreateRequest(
                "iPhone 15", null, "SKU1", BigDecimal.TEN, BigDecimal.valueOf(1500), null, null, null, true);

        service.update(8L, req);

        assertTrue(item.getSerialTracked());
        assertEquals(0, BigDecimal.ZERO.compareTo(item.getCantidad()));
    }

    @Test
    void createWithSerialTrackedAndNonZeroRequestedCantidadThrows() {
        TenantContext.set(TENANT_ID);
        Tenant tenant = new Tenant();
        tenant.setId(TENANT_ID);
        when(tenantRepo.findById(TENANT_ID)).thenReturn(Optional.of(tenant));

        InventarioCreateRequest req = new InventarioCreateRequest(
                "iPhone 15", null, "SKU1", BigDecimal.TEN, BigDecimal.valueOf(1500),
                BigDecimal.valueOf(3), null, null, true);

        assertThrows(IllegalArgumentException.class, () -> service.create(req));
    }

    @Test
    void createWithSerialTrackedAndZeroCantidadSucceeds() {
        TenantContext.set(TENANT_ID);
        Tenant tenant = new Tenant();
        tenant.setId(TENANT_ID);
        when(tenantRepo.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(inventarioRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InventarioCreateRequest req = new InventarioCreateRequest(
                "iPhone 15", null, "SKU1", BigDecimal.TEN, BigDecimal.valueOf(1500),
                null, null, null, true);

        var response = service.create(req);

        assertTrue(response.serialTracked());
        assertEquals(0, BigDecimal.ZERO.compareTo(response.cantidad()));
    }
}
