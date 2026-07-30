package com.example.demo.service;

import com.example.demo.config.TenantContext;
import com.example.demo.model.Invoice;
import com.example.demo.model.OrderPayments;
import com.example.demo.model.PaymentStatus;
import com.example.demo.model.Status;
import com.example.demo.model.OrderTracking;
import com.example.demo.repository.InvoiceRepo;
import com.example.demo.repository.OrderTrackingRepo;
import com.example.demo.repository.PaymentRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderTrackingService {

    private final OrderTrackingRepo orderTrackingRepository;
    private final InvoiceRepo invoiceRepo;
    private final PaymentRepo paymentRepo;

    public OrderTrackingService(OrderTrackingRepo orderTrackingRepository,
                                InvoiceRepo invoiceRepo,
                                PaymentRepo paymentRepo) {
        this.orderTrackingRepository = orderTrackingRepository;
        this.invoiceRepo = invoiceRepo;
        this.paymentRepo = paymentRepo;
    }

    public OrderTracking createForInvoice(Invoice Invoice) {
        OrderTracking order = new OrderTracking();
        order.setInvoice(Invoice);
        return orderTrackingRepository.save(order);
    }

    @Transactional
    public OrderTracking updateStatus(Long id, Status status) {
        Long tenantId = TenantContext.get();
        OrderTracking orderTracking = orderTrackingRepository.findByIdAndInvoice_Tenant_Id(id, tenantId)
                .orElseThrow(() -> new RuntimeException("OrderTracking not found"));
        if (status == Status.CERRADO) {
            settleOutstandingBalance(orderTracking);
        }
        orderTracking.setStatus(status);
        orderTracking.setUpdateAt(LocalDateTime.now());
        return orderTrackingRepository.save(orderTracking);
    }

    private void settleOutstandingBalance(OrderTracking orderTracking) {
        Invoice invoice = orderTracking.getInvoice();
        if (invoice == null) return;

        BigDecimal precio = invoice.getPrecio() != null ? invoice.getPrecio() : BigDecimal.ZERO;
        BigDecimal totalPaid = invoice.getOrderPayments() == null
                ? BigDecimal.ZERO
                : invoice.getOrderPayments().stream()
                        .map(OrderPayments::getAmount)
                        .filter(java.util.Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = precio.subtract(totalPaid);

        if (outstanding.compareTo(BigDecimal.ZERO) > 0) {
            OrderPayments adjustment = new OrderPayments();
            adjustment.setInvoice(invoice);
            adjustment.setTenant(invoice.getTenant());
            adjustment.setPaymentType("AJUSTE_CIERRE");
            adjustment.setAmount(outstanding);
            adjustment.setPaymentDate(LocalDate.now());
            adjustment.setPaymentMethod("AJUSTE");
            paymentRepo.save(adjustment);
        }

        invoice.setPagoStatus(PaymentStatus.PAGADO);
        invoiceRepo.save(invoice);
    }

    public List<OrderTracking> getAll() {
        return orderTrackingRepository.findAll();
    }

    public OrderTracking getByInvoiceId(Long invoiceId) {
        return orderTrackingRepository.findByInvoice_Id(invoiceId)
                .orElseThrow(() -> new RuntimeException("OrderTracking not found for Invoice ID " + invoiceId));
    }

    public long countByType(Status type) {
        return orderTrackingRepository.findByStatus(type).size();
    }

    public long countByTypeForTenant(Status type, Long tenantId) {
        return orderTrackingRepository.findByTenantIdAndStatus(tenantId, type).size();
    }

    public long countDueBetween(LocalDate today, LocalDate endOfWeek) {
        return orderTrackingRepository.countFechaEntrega(today, endOfWeek);
    }

    public long countDueBetweenForTenant(Long tenantId, LocalDate today, LocalDate endOfWeek) {
        return orderTrackingRepository.countFechaEntregaByTenant(tenantId, today, endOfWeek);
    }

    public List<OrderTracking> getLateOrders() {
        return orderTrackingRepository.findByStatus(Status.EN_DISPUTA);
    }

    public Map<String, Long> countOrdersByStatus() {
        return orderTrackingRepository.findAll().stream()
                .collect(Collectors.groupingBy(w -> w.getStatus().name(), Collectors.counting()));
    }

    public Map<String, Long> countOrdersByStatusForTenant(Long tenantId) {
        return orderTrackingRepository.countOrdersByStatusForTenant(tenantId).stream()
                .collect(Collectors.toMap(row -> ((Status) row[0]).name(), row -> (Long) row[1]));
    }
}
