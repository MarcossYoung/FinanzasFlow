package com.example.demo.service;

import com.example.demo.config.TenantContext;
import com.example.demo.model.Invoice;
import com.example.demo.model.Status;
import com.example.demo.model.OrderTracking;
import com.example.demo.repository.OrderTrackingRepo;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderTrackingService {

    private final OrderTrackingRepo orderTrackingRepository;

    public OrderTrackingService(OrderTrackingRepo orderTrackingRepository) {
        this.orderTrackingRepository = orderTrackingRepository;
    }

    public OrderTracking createForInvoice(Invoice Invoice) {
        OrderTracking order = new OrderTracking();
        order.setInvoice(Invoice);
        return orderTrackingRepository.save(order);
    }

    public OrderTracking updateStatus(Long id, Status status) {
        Long tenantId = TenantContext.get();
        OrderTracking orderTracking = orderTrackingRepository.findByIdAndInvoice_Tenant_Id(id, tenantId)
                .orElseThrow(() -> new RuntimeException("OrderTracking not found"));
        orderTracking.setStatus(status);
        orderTracking.setUpdateAt(LocalDateTime.now());
        return orderTrackingRepository.save(orderTracking);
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
