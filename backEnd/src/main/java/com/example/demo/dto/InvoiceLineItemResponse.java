package com.example.demo.dto;

import com.example.demo.model.InvoiceLineItem;

import java.math.BigDecimal;

public record InvoiceLineItemResponse(
        Long id,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        Long productoId,
        String productoNombre,
        BigDecimal costoUnitarioSnapshot
) {
    public static InvoiceLineItemResponse from(InvoiceLineItem item) {
        return new InvoiceLineItemResponse(
                item.getId(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal(),
                item.getProducto() != null ? item.getProducto().getId() : null,
                item.getProducto() != null ? item.getProducto().getNombre() : null,
                item.getCostoUnitarioSnapshot()
        );
    }
}
