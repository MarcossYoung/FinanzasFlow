package com.example.demo.controller;

import com.example.demo.dto.AjustarStockRequest;
import com.example.demo.dto.InventarioCreateRequest;
import com.example.demo.dto.InventarioResponse;
import com.example.demo.service.InventarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventario")
public class InventarioController {
    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @GetMapping
    public ResponseEntity<List<InventarioResponse>> list() {
        return ResponseEntity.ok(inventarioService.findByTenant());
    }

    @GetMapping("/search")
    public ResponseEntity<List<InventarioResponse>> search(@RequestParam String q) {
        return ResponseEntity.ok(inventarioService.search(q));
    }

    @PostMapping
    public ResponseEntity<InventarioResponse> create(@RequestBody InventarioCreateRequest req) {
        return ResponseEntity.ok(inventarioService.create(req));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InventarioResponse> update(@PathVariable Long id, @RequestBody InventarioCreateRequest req) {
        return ResponseEntity.ok(inventarioService.update(id, req));
    }

    @PostMapping("/{id}/ajustar-stock")
    public ResponseEntity<InventarioResponse> ajustarStock(@PathVariable Long id, @RequestBody AjustarStockRequest req) {
        return ResponseEntity.ok(inventarioService.ajustarStock(id, req));
    }

    @PatchMapping("/{id}/desactivar")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        inventarioService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}
