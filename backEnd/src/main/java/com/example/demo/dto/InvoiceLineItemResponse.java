package com.example.demo.dto;

import com.example.demo.model.InventoryUnit;
import com.example.demo.model.InvoiceLineItem;

import java.math.BigDecimal;
import java.util.List;

public record InvoiceLineItemResponse(
        Long id,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        Long productoId,
        String productoNombre,
        BigDecimal costoUnitarioSnapshot,
        Boolean serialTracked,
        List<Long> unitIds,
        List<String> unitSerials
) {
    public static InvoiceLineItemResponse from(InvoiceLineItem item) {
        List<InventoryUnit> soldUnits = item.getSoldUnits() != null ? item.getSoldUnits() : List.of();
        return new InvoiceLineItemResponse(
                item.getId(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal(),
                item.getProducto() != null ? item.getProducto().getId() : null,
                item.getProducto() != null ? item.getProducto().getNombre() : null,
                item.getCostoUnitarioSnapshot(),
                item.getProducto() != null ? item.getProducto().getSerialTracked() : null,
                soldUnits.stream().map(InventoryUnit::getId).toList(),
                soldUnits.stream().map(InventoryUnit::getSerial).toList()
        );
    }
}
