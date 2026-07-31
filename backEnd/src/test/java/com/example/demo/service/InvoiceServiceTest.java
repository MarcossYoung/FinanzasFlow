package com.example.demo.service;

import com.example.demo.config.TenantContext;
import com.example.demo.dto.InvoiceCreateRequest;
import com.example.demo.dto.InvoiceLineItemRequest;
import com.example.demo.dto.InvoiceUpdateDto;
import com.example.demo.exceptions.ResourceNotFoundException;
import com.example.demo.model.AppUser;
import com.example.demo.model.Inventario;
import com.example.demo.model.InventoryUnit;
import com.example.demo.model.InventoryUnitStatus;
import com.example.demo.model.Invoice;
import com.example.demo.model.InvoiceLineItem;
import com.example.demo.model.PaymentStatus;
import com.example.demo.model.Status;
import com.example.demo.model.Tenant;
import com.example.demo.model.OrderTracking;
import com.example.demo.repository.CustomerRepo;
import com.example.demo.repository.InventarioRepo;
import com.example.demo.repository.InventoryUnitRepo;
import com.example.demo.repository.InvoiceRepo;
import com.example.demo.repository.PaymentRepo;
import com.example.demo.repository.TenantRepo;
import com.example.demo.repository.UserRepo;
import com.example.demo.repository.OrderTrackingRepo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvoiceServiceTest {

    private final InvoiceRepo invoiceRepo = mock(InvoiceRepo.class);
    private final OrderTrackingRepo orderTrackingRepo = mock(OrderTrackingRepo.class);
    private final AppUserService userService = mock(AppUserService.class);
    private final PaymentRepo paymentRepo = mock(PaymentRepo.class);
    private final CustomerRepo customerRepo = mock(CustomerRepo.class);
    private final TenantRepo tenantRepo = mock(TenantRepo.class);
    private final UserRepo userRepo = mock(UserRepo.class);
    private final ActivityLogService activityLogService = mock(ActivityLogService.class);
    private final InventarioRepo inventarioRepo = mock(InventarioRepo.class);
    private final InventoryUnitRepo inventoryUnitRepo = mock(InventoryUnitRepo.class);
    private final InventoryUnitService inventoryUnitService = mock(InventoryUnitService.class);

    private final InvoiceService service = new InvoiceService(
            invoiceRepo, orderTrackingRepo, userService, paymentRepo,
            customerRepo, tenantRepo, userRepo, activityLogService, inventarioRepo,
            inventoryUnitRepo, inventoryUnitService);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void manualCreateDefaultsToEnGestionAndNullPagoStatus() {
        Tenant tenant = tenant();
        AppUser owner = owner(tenant);
        stubRepos(tenant, owner);

        service.createForTenant(minimalRequest(), 1L, 2L);

        ArgumentCaptor<OrderTracking> orderTrackingCaptor = ArgumentCaptor.forClass(OrderTracking.class);
        verify(orderTrackingRepo).save(orderTrackingCaptor.capture());
        assertEquals(Status.EN_GESTION, orderTrackingCaptor.getValue().getStatus());

        ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(invoiceRepo).save(invoiceCaptor.capture());
        assertNull(invoiceCaptor.getValue().getPagoStatus());
    }

    @Test
    void telegramOverrideCreatesCerradoAndPagado() {
        Tenant tenant = tenant();
        AppUser owner = owner(tenant);
        stubRepos(tenant, owner);

        service.createForTenant(minimalRequest(), 1L, 2L, Status.CERRADO, PaymentStatus.PAGADO);

        ArgumentCaptor<OrderTracking> orderTrackingCaptor = ArgumentCaptor.forClass(OrderTracking.class);
        verify(orderTrackingRepo).save(orderTrackingCaptor.capture());
        assertEquals(Status.CERRADO, orderTrackingCaptor.getValue().getStatus());

        ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(invoiceRepo).save(invoiceCaptor.capture());
        assertEquals(PaymentStatus.PAGADO, invoiceCaptor.getValue().getPagoStatus());
    }

    @Test
    void createWithProductoIdDecrementsNonSerialStock() {
        Tenant tenant = tenant();
        AppUser owner = owner(tenant);
        stubRepos(tenant, owner);
        TenantContext.set(1L);

        Inventario producto = inventarioItem(50L, false, BigDecimal.valueOf(10));
        when(inventarioRepo.findByIdAndTenant_Id(50L, 1L)).thenReturn(Optional.of(producto));

        InvoiceCreateRequest req = requestWithLineItem(50L, BigDecimal.ONE, null);
        service.createForTenant(req, 1L, 2L);

        assertEquals(0, BigDecimal.valueOf(9).compareTo(producto.getCantidad()));
    }

    @Test
    void createThrowsWhenNonSerialStockInsufficient() {
        Tenant tenant = tenant();
        AppUser owner = owner(tenant);
        stubRepos(tenant, owner);
        TenantContext.set(1L);

        Inventario producto = inventarioItem(51L, false, BigDecimal.ONE);
        when(inventarioRepo.findByIdAndTenant_Id(51L, 1L)).thenReturn(Optional.of(producto));

        InvoiceCreateRequest req = requestWithLineItem(51L, BigDecimal.valueOf(5), null);

        assertThrows(IllegalArgumentException.class, () -> service.createForTenant(req, 1L, 2L));
    }

    @Test
    void createMarksSerialUnitsSoldAndLinksLineItem() {
        Tenant tenant = tenant();
        AppUser owner = owner(tenant);
        stubRepos(tenant, owner);
        TenantContext.set(1L);

        Inventario producto = inventarioItem(60L, true, BigDecimal.ZERO);
        when(inventarioRepo.findByIdAndTenant_Id(60L, 1L)).thenReturn(Optional.of(producto));

        InventoryUnit unit = new InventoryUnit();
        unit.setId(101L);
        unit.setSerial("IMEI-101");
        unit.setStatus(InventoryUnitStatus.IN_STOCK);
        unit.setInventario(producto);
        when(inventoryUnitRepo.findByIdInAndTenant_Id(List.of(101L), 1L)).thenReturn(List.of(unit));
        when(inventoryUnitRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InvoiceCreateRequest req = requestWithLineItem(60L, BigDecimal.ONE, List.of(101L));
        service.createForTenant(req, 1L, 2L);

        assertEquals(InventoryUnitStatus.SOLD, unit.getStatus());
        assertNotNull(unit.getInvoiceLineItem());
        verify(inventoryUnitService, times(1)).refreshDerivedCantidad(producto);
    }

    @Test
    void updateRemovingProductoIdRestocksOldQuantity() throws ResourceNotFoundException {
        TenantContext.set(1L);
        Inventario producto = inventarioItem(70L, false, BigDecimal.valueOf(5));

        Invoice existing = existingInvoiceWithLineItem(200L, 300L, producto, BigDecimal.valueOf(2));
        when(invoiceRepo.findByIdAndTenant_Id(200L, 1L)).thenReturn(Optional.of(existing));
        when(invoiceRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InvoiceUpdateDto dto = new InvoiceUpdateDto();
        dto.setLineItems(List.of(new InvoiceLineItemRequest(null, "Sin producto", BigDecimal.ONE, BigDecimal.TEN, null, null)));

        service.update(200L, dto);

        assertEquals(0, BigDecimal.valueOf(7).compareTo(producto.getCantidad()));
    }

    @Test
    void updateKeepingSameProductAndQuantityDoesNotDoubleDecrement() throws ResourceNotFoundException {
        TenantContext.set(1L);
        Inventario producto = inventarioItem(71L, false, BigDecimal.valueOf(5));
        when(inventarioRepo.findByIdAndTenant_Id(71L, 1L)).thenReturn(Optional.of(producto));

        Invoice existing = existingInvoiceWithLineItem(201L, 301L, producto, BigDecimal.valueOf(2));
        when(invoiceRepo.findByIdAndTenant_Id(201L, 1L)).thenReturn(Optional.of(existing));
        when(invoiceRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InvoiceUpdateDto dto = new InvoiceUpdateDto();
        dto.setLineItems(List.of(new InvoiceLineItemRequest(null, "iPhone case", BigDecimal.valueOf(2), BigDecimal.TEN, 71L, null)));

        service.update(201L, dto);

        assertEquals(0, BigDecimal.valueOf(5).compareTo(producto.getCantidad()));
    }

    @Test
    void deleteRestocksLineItems() throws ResourceNotFoundException {
        TenantContext.set(1L);
        Inventario producto = inventarioItem(72L, false, BigDecimal.valueOf(1));

        Invoice existing = existingInvoiceWithLineItem(500L, 400L, producto, BigDecimal.valueOf(3));
        when(invoiceRepo.findByIdAndTenant_Id(500L, 1L)).thenReturn(Optional.of(existing));

        service.delete(500L);

        assertEquals(0, BigDecimal.valueOf(4).compareTo(producto.getCantidad()));
    }

    private Inventario inventarioItem(Long id, boolean serialTracked, BigDecimal cantidad) {
        Inventario item = new Inventario();
        item.setId(id);
        item.setNombre("iPhone 15");
        item.setSerialTracked(serialTracked);
        item.setCantidad(cantidad);
        item.setCostoUnitario(BigDecimal.valueOf(100));
        return item;
    }

    private InvoiceCreateRequest requestWithLineItem(Long productoId, BigDecimal quantity, List<Long> unitIds) {
        InvoiceLineItemRequest row = new InvoiceLineItemRequest(null, "iPhone", quantity, BigDecimal.valueOf(150), productoId, unitIds);
        return new InvoiceCreateRequest(
                null, "Test Invoice", 1L, null, null, null,
                null, null, null, null,
                null, null, null, List.of(row));
    }

    private Invoice existingInvoiceWithLineItem(long invoiceId, Long lineItemId, Inventario producto, BigDecimal quantity) {
        Invoice invoice = new Invoice();
        invoice.setId(invoiceId);
        invoice.setTitulo("Existing");

        InvoiceLineItem item = new InvoiceLineItem();
        item.setId(lineItemId);
        item.setInvoice(invoice);
        item.setDescription("iPhone case");
        item.setQuantity(quantity);
        item.setUnitPrice(BigDecimal.TEN);
        item.setSubtotal(quantity.multiply(BigDecimal.TEN));
        item.setProducto(producto);

        List<InvoiceLineItem> lineItems = new java.util.ArrayList<>();
        lineItems.add(item);
        invoice.setLineItems(lineItems);
        return invoice;
    }

    private Tenant tenant() {
        Tenant tenant = new Tenant();
        tenant.setId(1L);
        return tenant;
    }

    private AppUser owner(Tenant tenant) {
        AppUser owner = new AppUser();
        owner.setId(2L);
        owner.setTenant(tenant);
        return owner;
    }

    private void stubRepos(Tenant tenant, AppUser owner) {
        when(tenantRepo.findById(1L)).thenReturn(Optional.of(tenant));
        when(userRepo.findByIdAndTenant_Id(2L, 1L)).thenReturn(Optional.of(owner));
        when(invoiceRepo.save(any())).thenAnswer(invocation -> {
            Invoice invoice = invocation.getArgument(0);
            invoice.setId(10L);
            return invoice;
        });
        when(orderTrackingRepo.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private InvoiceCreateRequest minimalRequest() {
        return new InvoiceCreateRequest(
                null, "Test Invoice", 1L, null, null, null,
                null, null, new BigDecimal("100.00"), null,
                null, null, null, List.of());
    }
}
