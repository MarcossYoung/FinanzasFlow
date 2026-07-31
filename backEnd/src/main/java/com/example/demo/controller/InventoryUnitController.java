package com.example.demo.controller;

import com.example.demo.dto.InventarioResponse;
import com.example.demo.dto.InventoryUnitLookupResponse;
import com.example.demo.dto.InventoryUnitResponse;
import com.example.demo.dto.InventoryUnitSearchResult;
import com.example.demo.dto.InventoryUnitStatusUpdateRequest;
import com.example.demo.dto.RegisterUnitsRequest;
import com.example.demo.exceptions.ResourceNotFoundException;
import com.example.demo.model.InventoryUnitStatus;
import com.example.demo.service.InventoryUnitService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventario")
public class InventoryUnitController {
    private final InventoryUnitService inventoryUnitService;

    public InventoryUnitController(InventoryUnitService inventoryUnitService) {
        this.inventoryUnitService = inventoryUnitService;
    }

    @GetMapping("/{id}/units")
    public ResponseEntity<List<InventoryUnitResponse>> listUnits(@PathVariable Long id,
                                                                   @RequestParam(required = false) InventoryUnitStatus status) {
        return ResponseEntity.ok(inventoryUnitService.listUnits(id, status));
    }

    @PostMapping("/{id}/units")
    public ResponseEntity<InventarioResponse> registerUnits(@PathVariable Long id, @RequestBody RegisterUnitsRequest req) {
        return ResponseEntity.ok(inventoryUnitService.registerUnits(id, req.serials()));
    }

    @PatchMapping("/units/{unitId}/status")
    public ResponseEntity<InventoryUnitResponse> updateStatus(@PathVariable Long unitId, @RequestBody InventoryUnitStatusUpdateRequest req) {
        return ResponseEntity.ok(inventoryUnitService.updateUnitStatus(unitId, req.status()));
    }

    @GetMapping("/units/search")
    public ResponseEntity<List<InventoryUnitSearchResult>> search(@RequestParam String q) {
        return ResponseEntity.ok(inventoryUnitService.search(q));
    }

    @GetMapping("/units/lookup")
    public ResponseEntity<InventoryUnitLookupResponse> lookup(@RequestParam String serial) throws ResourceNotFoundException {
        return ResponseEntity.ok(inventoryUnitService.findBySerial(serial));
    }
}
