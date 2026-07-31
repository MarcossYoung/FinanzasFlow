package com.example.demo.dto;

import com.example.demo.model.InventoryUnit;
import com.example.demo.model.InventoryUnitStatus;

public record InventoryUnitSearchResult(
        Long id,
        String serial,
        InventoryUnitStatus status,
        Long inventarioId,
        String productoNombre
) {
    public static InventoryUnitSearchResult from(InventoryUnit u) {
        return new InventoryUnitSearchResult(
                u.getId(),
                u.getSerial(),
                u.getStatus(),
                u.getInventario() != null ? u.getInventario().getId() : null,
                u.getInventario() != null ? u.getInventario().getNombre() : null
        );
    }
}
