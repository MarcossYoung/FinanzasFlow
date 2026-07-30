package com.example.demo.controller;

import com.example.demo.dto.ProveedorCreateRequest;
import com.example.demo.dto.ProveedorResponse;
import com.example.demo.service.ProveedorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
public class ProveedorController {
    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @GetMapping
    public ResponseEntity<List<ProveedorResponse>> list() {
        return ResponseEntity.ok(proveedorService.findByTenant());
    }

    @PostMapping
    public ResponseEntity<ProveedorResponse> create(@RequestBody ProveedorCreateRequest req) {
        return ResponseEntity.ok(proveedorService.create(req));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProveedorResponse> update(@PathVariable Long id, @RequestBody ProveedorCreateRequest req) {
        return ResponseEntity.ok(proveedorService.update(id, req));
    }

    @PatchMapping("/{id}/desactivar")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        proveedorService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}
