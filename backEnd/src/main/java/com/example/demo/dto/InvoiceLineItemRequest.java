package com.example.demo.dto;

import java.math.BigDecimal;
import java.util.List;

public record InvoiceLineItemRequest(
        Long id,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        Long productoId,
        List<Long> inventoryUnitIds
) {
}
