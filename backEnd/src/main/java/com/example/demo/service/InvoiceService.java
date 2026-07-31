package com.example.demo.service;

import com.example.demo.dto.InvoiceCreateRequest;
import com.example.demo.dto.InvoiceLineItemRequest;
import com.example.demo.dto.InvoiceResponse;
import com.example.demo.dto.InvoiceUpdateDto;
import com.example.demo.config.TenantContext;
import com.example.demo.exceptions.ResourceNotFoundException;
import com.example.demo.model.*;
import com.example.demo.repository.CustomerRepo;
import com.example.demo.repository.InventarioRepo;
import com.example.demo.repository.InventoryUnitRepo;
import com.example.demo.repository.PaymentRepo;
import com.example.demo.repository.InvoiceRepo;
import com.example.demo.repository.TenantRepo;
import com.example.demo.repository.UserRepo;
import com.example.demo.repository.OrderTrackingRepo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class InvoiceService {

    private final InvoiceRepo InvoiceRepo;
    private final OrderTrackingRepo orderTrackingRepo;
    private final AppUserService userService;
    private final PaymentRepo orderPaymentsRepo;
    private final CustomerRepo customerRepo;
    private final TenantRepo tenantRepo;
    private final UserRepo userRepo;
    private final ActivityLogService activityLogService;
    private final InventarioRepo inventarioRepo;
    private final InventoryUnitRepo inventoryUnitRepo;
    private final InventoryUnitService inventoryUnitService;

    public InvoiceService(InvoiceRepo InvoiceRepo,
                          OrderTrackingRepo orderTrackingRepo,
                          AppUserService userService,
                          PaymentRepo orderPaymentsRepo,
                          CustomerRepo customerRepo,
                          TenantRepo tenantRepo,
                          UserRepo userRepo,
                          ActivityLogService activityLogService,
                          InventarioRepo inventarioRepo,
                          InventoryUnitRepo inventoryUnitRepo,
                          InventoryUnitService inventoryUnitService) {
        this.InvoiceRepo = InvoiceRepo;
        this.orderTrackingRepo = orderTrackingRepo;
        this.userService = userService;
        this.orderPaymentsRepo = orderPaymentsRepo;
        this.customerRepo = customerRepo;
        this.tenantRepo = tenantRepo;
        this.userRepo = userRepo;
        this.activityLogService = activityLogService;
        this.inventarioRepo = inventarioRepo;
        this.inventoryUnitRepo = inventoryUnitRepo;
        this.inventoryUnitService = inventoryUnitService;
    }

    // ---------------- CREATE ----------------

    @Transactional
    public InvoiceResponse createProduct(InvoiceCreateRequest req) {
        AppUser owner = userService.getCurrentUser();
        if (owner == null || owner.getTenant() == null) {
            throw new IllegalStateException("Authenticated tenant owner is required");
        }
        return createInternal(req, owner.getTenant(), owner, Status.EN_GESTION, null);
    }

    @Transactional
    public InvoiceResponse createForTenant(InvoiceCreateRequest req, Long tenantId, Long ownerId) {
        Tenant tenant = tenantRepo.findById(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Tenant not found"));
        AppUser owner = userRepo.findByIdAndTenant_Id(ownerId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Owner does not belong to tenant"));
        return createInternal(req, tenant, owner, Status.EN_GESTION, null);
    }

    @Transactional
    public InvoiceResponse createForTenant(InvoiceCreateRequest req, Long tenantId, Long ownerId,
                                           Status initialOrderTrackingStatus, PaymentStatus initialPaymentStatus) {
        Tenant tenant = tenantRepo.findById(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Tenant not found"));
        AppUser owner = userRepo.findByIdAndTenant_Id(ownerId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Owner does not belong to tenant"));
        return createInternal(req, tenant, owner, initialOrderTrackingStatus, initialPaymentStatus);
    }

    private InvoiceResponse createInternal(InvoiceCreateRequest req, Tenant tenant, AppUser owner,
                                           Status initialOrderTrackingStatus, PaymentStatus initialPaymentStatus) {
        Invoice p = new Invoice();

        p.setTitulo(req.titulo());
        p.setCantidad(req.cantidad() != null ? req.cantidad() : 0L);
        p.setStartDate(req.startDate() != null ? req.startDate() : LocalDate.now());
        p.setFechaEntrega(req.fechaEntrega());
        p.setFechaEstimada(req.fechaEstimada() != null
                ? req.fechaEstimada()
                : (req.fechaEntrega() != null ? req.fechaEntrega() : p.getStartDate().plusDays(35)));
        p.setFoto(req.foto());
        p.setNotas(req.notas());
        p.setOwner(owner);
        p.setTenant(tenant);
        if (req.customerId() != null) {
            Customer customer = customerRepo.findByIdAndTenant_Id(req.customerId(), tenant.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Customer does not belong to tenant"));
            p.setCustomer(customer);
        }
        p.setClientPhone(req.clientPhone());
        List<LineItemPlan> stockPlans = prepareLineItems(p, req.lineItems());
        p.setPrecio(resolveInvoiceTotal(req.precio(), p));
        if (initialPaymentStatus != null) {
            p.setPagoStatus(initialPaymentStatus);
        }

        Invoice saved = InvoiceRepo.save(p);
        applyStockConsumption(stockPlans);

        // OrderTracking creation
        OrderTracking tracking = new OrderTracking();
        tracking.setInvoice(saved);
        tracking.setStatus(initialOrderTrackingStatus != null ? initialOrderTrackingStatus : Status.EN_GESTION);
        tracking.setUpdateAt(LocalDateTime.now());

        orderTrackingRepo.save(tracking);

        saved.setOrderTracking(tracking);

        // ----- CREATE PAYMENT: DEPOSIT -----
        if (req.amount() != null) {
            OrderPayments deposit = new OrderPayments();
            deposit.setInvoice(saved);
            deposit.setTenant(saved.getTenant());
            deposit.setPaymentType("DEPOSIT");
            deposit.setAmount(req.amount());

            LocalDate depositDate =
                    (req.startDate() != null) ? req.startDate() : LocalDate.now();
            deposit.setPaymentDate(depositDate);

            orderPaymentsRepo.save(deposit);
        }

        activityLogService.record(tenant.getId(), ActivityLogService.INVOICE_CREATED, owner.getId());

        return InvoiceResponse.from(saved);
    }

    // ---------------- READ (unchanged) ----------------

    public InvoiceResponse getById(long id) throws ResourceNotFoundException {
        Invoice p = findOwnedInvoice(id);
        return InvoiceResponse.from(p);
    }

    public Page<InvoiceResponse> getAll(Pageable pageable) {
        Long tenantId = currentTenantId();
        return InvoiceRepo.findByTenant_Id(tenantId, pageable).map(InvoiceResponse::from);
    }


    // ---------------- UPDATE ----------------

    @Transactional
    public InvoiceResponse update(Long id, InvoiceUpdateDto dto) throws ResourceNotFoundException {
        Invoice Invoice = findOwnedInvoice(id);

        List<LineItemPlan> stockPlans = applyProductUpdates(Invoice, dto);

        Invoice saved = InvoiceRepo.save(Invoice);
        applyStockConsumption(stockPlans);

        // ----- CREATE PAYMENT: RESTO -----
        if (dto.getAmount() != null) {
            OrderPayments pago = new OrderPayments();
            pago.setInvoice(saved);
            pago.setTenant(saved.getTenant());
            pago.setPaymentType(dto.getPaymentType());
            pago.setAmount(dto.getAmount());
            pago.setPaymentDate(LocalDate.now());

            orderPaymentsRepo.save(pago);
        }

        return InvoiceResponse.from(saved);
    }

    private List<LineItemPlan> applyProductUpdates(Invoice Invoice, InvoiceUpdateDto dto) {
        if (dto.getTitulo() != null) Invoice.setTitulo(dto.getTitulo());
        if (dto.getNotas() != null) Invoice.setNotas(dto.getNotas());
        if (dto.getFoto() != null) Invoice.setFoto(dto.getFoto());
        if (dto.getCantidad() != null) Invoice.setCantidad(dto.getCantidad());
        if (dto.getClientPhone() != null) Invoice.setClientPhone(dto.getClientPhone());
        if (dto.getCustomerId() != null) {
            customerRepo.findByIdAndTenant_Id(dto.getCustomerId(), currentTenantId()).ifPresent(Invoice::setCustomer);
        }
        List<LineItemPlan> stockPlans = List.of();
        if (dto.getLineItems() != null) {
            stockPlans = prepareLineItems(Invoice, dto.getLineItems());
            Invoice.setPrecio(resolveInvoiceTotal(dto.getPrecio(), Invoice));
        } else if (dto.getPrecio() != null) {
            Invoice.setPrecio(dto.getPrecio());
        }

        if (dto.getFechaEstimada() != null && !dto.getFechaEstimada().isBlank()) {
            Invoice.setFechaEstimada(LocalDate.parse(dto.getFechaEstimada()));
        }
        if (dto.getFechaEntrega() != null && !dto.getFechaEntrega().isBlank()) {
            Invoice.setFechaEntrega(LocalDate.parse(dto.getFechaEntrega()));
        }

        if (dto.getAssignedUserId() != null) {
            AppUser newOwner = userService.getUserById(dto.getAssignedUserId());
            if (newOwner != null) Invoice.setOwner(newOwner);
        }

        OrderTracking tracking = Invoice.getOrderTracking();
        if (tracking != null) {
            if (dto.getOrderTrackingStatus() != null) tracking.setStatus(dto.getOrderTrackingStatus());
            tracking.setUpdateAt(LocalDateTime.now());
        }

        return stockPlans;
    }

    private record LineItemPlan(InvoiceLineItem item, Inventario producto, BigDecimal quantity, List<Long> unitIds) {
    }

    private List<LineItemPlan> prepareLineItems(Invoice invoice, List<InvoiceLineItemRequest> rows) {
        restockExistingLineItems(invoice.getLineItems());
        invoice.getLineItems().clear();

        List<LineItemPlan> plans = new ArrayList<>();
        if (rows == null) return plans;

        for (InvoiceLineItemRequest row : rows) {
            if (row == null || row.description() == null || row.description().isBlank()) {
                continue;
            }

            BigDecimal quantity = normalizeQuantity(row.quantity());
            BigDecimal unitPrice = normalizeMoney(row.unitPrice());
            if (quantity.compareTo(BigDecimal.ZERO) <= 0 && unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            InvoiceLineItem item = new InvoiceLineItem();
            item.setInvoice(invoice);
            item.setDescription(row.description().trim());
            item.setQuantity(quantity);
            item.setUnitPrice(unitPrice);
            item.setSubtotal(quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP));

            Inventario producto = null;
            if (row.productoId() != null) {
                producto = inventarioRepo.findByIdAndTenant_Id(row.productoId(), currentTenantId())
                        .orElse(null);
                if (producto != null) {
                    item.setProducto(producto);
                    item.setCostoUnitarioSnapshot(producto.getCostoUnitario());
                }
            }
            invoice.getLineItems().add(item);
            if (producto != null) {
                plans.add(new LineItemPlan(item, producto, quantity, row.inventoryUnitIds()));
            }
        }
        return plans;
    }

    /**
     * Restores stock for line items that are about to be removed/replaced (invoice edit or delete),
     * before {@code orphanRemoval} deletes them. Must run before the old line items are cleared/lost.
     */
    private void restockExistingLineItems(List<InvoiceLineItem> oldItems) {
        if (oldItems == null || oldItems.isEmpty()) return;

        List<Long> oldItemIds = oldItems.stream()
                .map(InvoiceLineItem::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, List<InventoryUnit>> unitsByLineItem = oldItemIds.isEmpty()
                ? Map.of()
                : inventoryUnitRepo.findByInvoiceLineItem_IdIn(oldItemIds).stream()
                        .collect(Collectors.groupingBy(u -> u.getInvoiceLineItem().getId()));

        for (InvoiceLineItem old : oldItems) {
            Inventario producto = old.getProducto();
            if (producto == null) continue;

            if (Boolean.TRUE.equals(producto.getSerialTracked())) {
                List<InventoryUnit> units = unitsByLineItem.getOrDefault(old.getId(), List.of());
                for (InventoryUnit unit : units) {
                    unit.setStatus(InventoryUnitStatus.IN_STOCK);
                    unit.setInvoiceLineItem(null);
                    unit.setSoldAt(null);
                    inventoryUnitRepo.save(unit);
                }
                if (!units.isEmpty()) {
                    inventoryUnitService.refreshDerivedCantidad(producto);
                }
            } else {
                BigDecimal current = producto.getCantidad() != null ? producto.getCantidad() : BigDecimal.ZERO;
                BigDecimal oldQuantity = old.getQuantity() != null ? old.getQuantity() : BigDecimal.ZERO;
                producto.setCantidad(current.add(oldQuantity));
                inventarioRepo.save(producto);
            }
        }
    }

    /**
     * Consumes stock for newly-assigned line items. Must run after the invoice (and its line items)
     * have been persisted, since serial-tracked units link back to the line item's generated id.
     */
    private void applyStockConsumption(List<LineItemPlan> plans) {
        for (LineItemPlan plan : plans) {
            Inventario producto = plan.producto();
            if (Boolean.TRUE.equals(producto.getSerialTracked())) {
                List<Long> unitIds = plan.unitIds() != null ? plan.unitIds() : List.of();
                if (BigDecimal.valueOf(unitIds.size()).compareTo(plan.quantity()) != 0) {
                    throw new IllegalArgumentException(
                            "Debe seleccionar exactamente " + plan.quantity() + " unidad(es) para " + producto.getNombre());
                }
                List<InventoryUnit> units = unitIds.isEmpty()
                        ? List.of()
                        : inventoryUnitRepo.findByIdInAndTenant_Id(unitIds, currentTenantId());
                if (units.size() != unitIds.size()) {
                    throw new IllegalArgumentException("Una o mas unidades seleccionadas no existen");
                }
                for (InventoryUnit unit : units) {
                    if (unit.getInventario() == null || !unit.getInventario().getId().equals(producto.getId())) {
                        throw new IllegalArgumentException("La unidad " + unit.getSerial() + " no pertenece al producto seleccionado");
                    }
                    if (unit.getStatus() != InventoryUnitStatus.IN_STOCK) {
                        throw new IllegalArgumentException("La unidad " + unit.getSerial() + " ya fue vendida o no esta disponible");
                    }
                    unit.setStatus(InventoryUnitStatus.SOLD);
                    unit.setInvoiceLineItem(plan.item());
                    unit.setSoldAt(LocalDateTime.now());
                    inventoryUnitRepo.save(unit);
                }
                if (!units.isEmpty()) {
                    inventoryUnitService.refreshDerivedCantidad(producto);
                }
            } else {
                BigDecimal available = producto.getCantidad() != null ? producto.getCantidad() : BigDecimal.ZERO;
                if (available.compareTo(plan.quantity()) < 0) {
                    throw new IllegalArgumentException("Stock insuficiente para " + producto.getNombre()
                            + ": disponible " + available + ", solicitado " + plan.quantity());
                }
                producto.setCantidad(available.subtract(plan.quantity()));
                inventarioRepo.save(producto);
            }
        }
    }

    private BigDecimal resolveInvoiceTotal(BigDecimal fallback, Invoice invoice) {
        if (invoice.getLineItems() == null || invoice.getLineItems().isEmpty()) {
            return normalizeMoney(fallback);
        }
        return invoice.getLineItems().stream()
                .map(InvoiceLineItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal normalizeMoney(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal normalizeQuantity(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(3, RoundingMode.HALF_UP);
    }

    // ---------------- DELETE ----------------

    @Transactional
    public boolean delete(Long id) throws ResourceNotFoundException {
        Invoice Invoice = findOwnedInvoice(id);

        restockExistingLineItems(Invoice.getLineItems());

        orderTrackingRepo.findByInvoice_Id(id).ifPresent(orderTrackingRepo::delete);

        // delete ALL payments for this Invoice (OneToMany)
        List<OrderPayments> payments = orderPaymentsRepo.findAllByInvoice_IdAndTenant_Id(id, currentTenantId());
        if (!payments.isEmpty()) {
            orderPaymentsRepo.deleteAll(payments);
        }

        InvoiceRepo.delete(Invoice);
        return true;
    }

    public void guardar(Invoice p) {
        InvoiceRepo.save(p);
    }
    public List<InvoiceResponse> getProductsDueThisWeek() {
        Long tenantId = currentTenantId();
        LocalDate today = LocalDate.now().with(ChronoField.DAY_OF_WEEK, 1);
        LocalDate endOfWeek = today.plusDays(7);

        List<Invoice> products = InvoiceRepo.findTop200ByFechaEstimadaBetweenAndTenant_IdOrderByFechaEstimadaAsc(today, endOfWeek, tenantId);

        return products.stream()
                .map(InvoiceResponse::from)
                .collect(Collectors.toList());
    }

    public long countOrders() {
        Long tenantId = currentTenantId();
        return tenantId == null ? InvoiceRepo.count() : InvoiceRepo.countByTenant_Id(tenantId);
    }



    public List<Object[]> findTopProducts() {
        Long tenantId = currentTenantId();
        return tenantId == null ? InvoiceRepo.findTopOrders() : InvoiceRepo.findTopOrdersByTenant(tenantId);
    }
    public Invoice findByTitle(String title) {
        Long tenantId = currentTenantId();
        return InvoiceRepo.findByTituloAndTenant_Id(title, tenantId)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));
    }

    public Page<InvoiceResponse> searchByTitle(String query, Pageable pageable) {
        return InvoiceRepo.searchByTituloAndTenant(query, currentTenantId(), pageable).map(InvoiceResponse::from);
    }

    public List<InvoiceResponse> getProductsPastDue() {
        Long tenantId = currentTenantId();
        List<Invoice> products = InvoiceRepo.findTop200ByOrderTrackingStatusAndTenant_IdOrderByIdDesc(Status.EN_DISPUTA, tenantId);

        return products.stream()
                .map(InvoiceResponse::from)
                .collect(Collectors.toList());
    }

    public List<InvoiceResponse> getProductsNotPickedUp(){
        Long tenantId = currentTenantId();
        List<Invoice> products = InvoiceRepo.findTop200ByOrderTrackingStatusAndTenant_IdOrderByIdDesc(Status.PROMETIO_PAGO, tenantId);

        return products.stream()
                .map(InvoiceResponse::from)
                .collect(Collectors.toList());
    }

    public Page<InvoiceResponse> searchWithFilters(
            String titulo, String orderTrackingStatusStr,
            String from, String to, Pageable pageable) {

        Status orderTrackingStatus = null;
        if (orderTrackingStatusStr != null && !orderTrackingStatusStr.isBlank()) {
            try { orderTrackingStatus = Status.valueOf(orderTrackingStatusStr.toUpperCase()); } catch (Exception ignored) {}
        }

        LocalDate fromDate = (from != null && !from.isBlank()) ? LocalDate.parse(from) : null;
        LocalDate toDate = (to != null && !to.isBlank()) ? LocalDate.parse(to) : null;

        String tituloParam = (titulo != null && !titulo.isBlank()) ? titulo : null;

        Long tenantId = currentTenantId();
        return InvoiceRepo.filterProductsByTenant(
                tenantId, tituloParam, orderTrackingStatus, fromDate, toDate, pageable
        ).map(InvoiceResponse::from);
    }

    private Long currentTenantId() {
        return TenantContext.get();
    }

    private Invoice findOwnedInvoice(Long id) throws ResourceNotFoundException {
        Long tenantId = currentTenantId();
        if (tenantId == null) {
            throw new ResourceNotFoundException("Invoice not found with ID: " + id);
        }
        return InvoiceRepo.findByIdAndTenant_Id(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with ID: " + id));
    }

    private Tenant currentTenant() {
        Long tenantId = TenantContext.get();
        if (tenantId != null) {
            return tenantRepo.findById(tenantId).orElse(null);
        }
        return tenantRepo.findAll().stream().findFirst().orElse(null);
    }
}
