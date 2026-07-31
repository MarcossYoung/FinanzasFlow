package com.example.demo.dto;

import com.example.demo.model.Inventario;

import java.math.BigDecimal;

public record InventarioResponse(
        Long id,
        Long tenantId,
        String nombre,
        String descripcion,
        String sku,
        BigDecimal costoUnitario,
        BigDecimal precioVenta,
        BigDecimal cantidad,
        BigDecimal stockMinimo,
        Long proveedorId,
        String proveedorNombre,
        Boolean activo,
        Boolean serialTracked
) {
    public static InventarioResponse from(Inventario i) {
        return new InventarioResponse(
                i.getId(),
                i.getTenant() != null ? i.getTenant().getId() : null,
                i.getNombre(),
                i.getDescripcion(),
                i.getSku(),
                i.getCostoUnitario(),
                i.getPrecioVenta(),
                i.getCantidad(),
                i.getStockMinimo(),
                i.getProveedor() != null ? i.getProveedor().getId() : null,
                i.getProveedor() != null ? i.getProveedor().getNombre() : null,
                i.getActivo(),
                i.getSerialTracked()
        );
    }
}
