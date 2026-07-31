package com.example.demo.service;

import com.example.demo.config.TenantContext;
import com.example.demo.dto.ProveedorCreateRequest;
import com.example.demo.dto.ProveedorResponse;
import com.example.demo.model.Proveedor;
import com.example.demo.model.Tenant;
import com.example.demo.repository.ProveedorRepo;
import com.example.demo.repository.TenantRepo;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProveedorService {
    private final ProveedorRepo proveedorRepo;
    private final TenantRepo tenantRepo;

    public ProveedorService(ProveedorRepo proveedorRepo, TenantRepo tenantRepo) {
        this.proveedorRepo = proveedorRepo;
        this.tenantRepo = tenantRepo;
    }

    public List<ProveedorResponse> findByTenant() {
        return proveedorRepo.findByTenant_Id(tenantId()).stream()
                .map(ProveedorResponse::from)
                .toList();
    }

    public ProveedorResponse create(ProveedorCreateRequest req) {
        if (req.nombre() == null || req.nombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del proveedor es obligatorio");
        }
        Proveedor proveedor = new Proveedor();
        apply(proveedor, req);
        proveedor.setTenant(tenant());
        proveedor.setActivo(true);
        proveedor.setCreatedAt(LocalDateTime.now());
        return ProveedorResponse.from(proveedorRepo.save(proveedor));
    }

    public ProveedorResponse update(Long id, ProveedorCreateRequest req) {
        if (req.nombre() == null || req.nombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del proveedor es obligatorio");
        }
        Proveedor proveedor = proveedorRepo.findByIdAndTenant_Id(id, tenantId())
                .orElseThrow(() -> new RuntimeException("Proveedor not found: " + id));
        apply(proveedor, req);
        return ProveedorResponse.from(proveedorRepo.save(proveedor));
    }

    public void desactivar(Long id) {
        Proveedor proveedor = proveedorRepo.findByIdAndTenant_Id(id, tenantId())
                .orElseThrow(() -> new RuntimeException("Proveedor not found: " + id));
        proveedor.setActivo(false);
        proveedorRepo.save(proveedor);
    }

    private void apply(Proveedor proveedor, ProveedorCreateRequest req) {
        proveedor.setNombre(req.nombre());
        proveedor.setCuit(req.cuit());
        proveedor.setContactoNombre(req.contactoNombre());
        proveedor.setTelefono(req.telefono());
        proveedor.setEmail(req.email());
        proveedor.setCondicionesPago(req.condicionesPago());
        proveedor.setNotas(req.notas());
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
