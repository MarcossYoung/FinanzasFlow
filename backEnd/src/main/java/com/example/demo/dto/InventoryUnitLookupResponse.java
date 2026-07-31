package com.example.demo.dto;

import com.example.demo.model.InventoryUnit;
import com.example.demo.model.InventoryUnitStatus;
import com.example.demo.model.InvoiceLineItem;

public record InventoryUnitLookupResponse(
        Long unitId,
        String serial,
        InventoryUnitStatus status,
        Long inventarioId,
        String productoNombre,
        Long invoiceId,
        String invoiceTitulo,
        Long customerId,
        String customerNombre
) {
    public static InventoryUnitLookupResponse from(InventoryUnit u) {
        InvoiceLineItem li = u.getInvoiceLineItem();
        Long invoiceId = null;
        String invoiceTitulo = null;
        Long customerId = null;
        String customerNombre = null;
        if (li != null && li.getInvoice() != null) {
            invoiceId = li.getInvoice().getId();
            invoiceTitulo = li.getInvoice().getTitulo();
            if (li.getInvoice().getCustomer() != null) {
                customerId = li.getInvoice().getCustomer().getId();
                customerNombre = li.getInvoice().getCustomer().getName();
            }
        }
        return new InventoryUnitLookupResponse(
                u.getId(),
                u.getSerial(),
                u.getStatus(),
                u.getInventario() != null ? u.getInventario().getId() : null,
                u.getInventario() != null ? u.getInventario().getNombre() : null,
                invoiceId,
                invoiceTitulo,
                customerId,
                customerNombre
        );
    }
}
