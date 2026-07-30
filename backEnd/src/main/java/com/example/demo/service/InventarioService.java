package com.example.demo.service;

import com.example.demo.config.TenantContext;
import com.example.demo.dto.AjustarStockRequest;
import com.example.demo.dto.InventarioCreateRequest;
import com.example.demo.dto.InventarioResponse;
import com.example.demo.model.Inventario;
import com.example.demo.model.Proveedor;
import com.example.demo.model.Tenant;
import com.example.demo.repository.InventarioRepo;
import com.example.demo.repository.ProveedorRepo;
import com.example.demo.repository.TenantRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class InventarioService {
    private final InventarioRepo inventarioRepo;
    private final TenantRepo tenantRepo;
    private final ProveedorRepo proveedorRepo;

    public InventarioService(InventarioRepo inventarioRepo, TenantRepo tenantRepo, ProveedorRepo proveedorRepo) {
        this.inventarioRepo = inventarioRepo;
        this.tenantRepo = tenantRepo;
        this.proveedorRepo = proveedorRepo;
    }

    public List<InventarioResponse> findByTenant() {
        return inventarioRepo.findByTenant_Id(tenantId()).stream()
                .map(InventarioResponse::from)
                .toList();
    }

    @Transactional
    public InventarioResponse create(InventarioCreateRequest req) {
        if (req.nombre() == null || req.nombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del producto es obligatorio");
        }
        Inventario item = new Inventario();
        apply(item, req);
        item.setTenant(tenant());
        item.setActivo(true);
        item.setCreatedAt(LocalDateTime.now());
        return InventarioResponse.from(inventarioRepo.save(item));
    }

    @Transactional
    public InventarioResponse update(Long id, InventarioCreateRequest req) {
        if (req.nombre() == null || req.nombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del producto es obligatorio");
        }
        Inventario item = inventarioRepo.findByIdAndTenant_Id(id, tenantId())
                .orElseThrow(() -> new RuntimeException("Inventario item not found: " + id));
        apply(item, req);
        return InventarioResponse.from(inventarioRepo.save(item));
    }

    @Transactional
    public InventarioResponse ajustarStock(Long id, AjustarStockRequest req) {
        Inventario item = inventarioRepo.findByIdAndTenant_Id(id, tenantId())
                .orElseThrow(() -> new RuntimeException("Inventario item not found: " + id));
        if (req.delta() == null) {
            throw new IllegalArgumentException("El ajuste (delta) es obligatorio");
        }
        BigDecimal current = item.getCantidad() != null ? item.getCantidad() : BigDecimal.ZERO;
        BigDecimal nuevaCantidad = current.add(req.delta());
        if (nuevaCantidad.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El ajuste dejaria el stock en negativo");
        }
        item.setCantidad(nuevaCantidad);
        return InventarioResponse.from(inventarioRepo.save(item));
    }

    public void desactivar(Long id) {
        Inventario item = inventarioRepo.findByIdAndTenant_Id(id, tenantId())
                .orElseThrow(() -> new RuntimeException("Inventario item not found: " + id));
        item.setActivo(false);
        inventarioRepo.save(item);
    }

    private void apply(Inventario item, InventarioCreateRequest req) {
        item.setNombre(req.nombre());
        item.setDescripcion(req.descripcion());
        item.setSku(req.sku());
        item.setCostoUnitario(req.costoUnitario() != null ? req.costoUnitario() : BigDecimal.ZERO);
        item.setPrecioVenta(req.precioVenta());
        item.setCantidad(req.cantidad() != null ? req.cantidad() : BigDecimal.ZERO);
        item.setStockMinimo(req.stockMinimo());
        if (req.proveedorId() != null) {
            Proveedor proveedor = proveedorRepo.findByIdAndTenant_Id(req.proveedorId(), tenantId())
                    .orElseThrow(() -> new IllegalArgumentException("Proveedor does not belong to tenant"));
            item.setProveedor(proveedor);
        } else {
            item.setProveedor(null);
        }
    }

    private Long tenantId() {
        Long tenantId = TenantContext.get();
        if (tenantId != null) return tenantId;
        throw new RuntimeException("Tenant not available");
    }

    private Tenant tenant() {
        return tenantRepo.findById(tenantId()).orElseThrow(() -> new RuntimeException("Tenant not found"));
    }
}
