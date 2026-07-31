package com.example.demo.dto;

import java.math.BigDecimal;

public record InventarioCreateRequest(
        String nombre,
        String descripcion,
        String sku,
        BigDecimal costoUnitario,
        BigDecimal precioVenta,
        BigDecimal cantidad,
        BigDecimal stockMinimo,
        Long proveedorId,
        Boolean serialTracked
) {
}
