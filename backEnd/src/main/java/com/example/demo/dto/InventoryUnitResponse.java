package com.example.demo.dto;

import com.example.demo.model.InventoryUnit;
import com.example.demo.model.InventoryUnitStatus;

import java.time.LocalDateTime;

public record InventoryUnitResponse(
        Long id,
        Long inventarioId,
        String serial,
        InventoryUnitStatus status,
        Long invoiceLineItemId,
        Long invoiceId,
        LocalDateTime createdAt,
        LocalDateTime soldAt
) {
    public static InventoryUnitResponse from(InventoryUnit u) {
        Long invoiceLineItemId = u.getInvoiceLineItem() != null ? u.getInvoiceLineItem().getId() : null;
        Long invoiceId = (u.getInvoiceLineItem() != null && u.getInvoiceLineItem().getInvoice() != null)
                ? u.getInvoiceLineItem().getInvoice().getId() : null;
        return new InventoryUnitResponse(
                u.getId(),
                u.getInventario() != null ? u.getInventario().getId() : null,
                u.getSerial(),
                u.getStatus(),
                invoiceLineItemId,
                invoiceId,
                u.getCreatedAt(),
                u.getSoldAt()
        );
    }
}
