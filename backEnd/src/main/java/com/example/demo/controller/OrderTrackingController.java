package com.example.demo.controller;

import com.example.demo.model.Status;
import com.example.demo.model.OrderTracking;
import com.example.demo.service.OrderTrackingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/order-tracking")
public class OrderTrackingController {

    @Autowired
    private OrderTrackingService orderTrackingService;

    @PutMapping("/{id}/status")
    public ResponseEntity<OrderTracking> updateStatus(
            @PathVariable Long id,
            @RequestParam Status status
    ) {
        OrderTracking updated = orderTrackingService.updateStatus(id, status);
        return ResponseEntity.ok(updated);
    }

    @GetMapping
    public ResponseEntity<List<OrderTracking>> getAll() {
        return ResponseEntity.ok(orderTrackingService.getAll());
    }

    @GetMapping("/invoice/{invoiceId}")
    public ResponseEntity<OrderTracking> getByInvoice(@PathVariable Long invoiceId) {
        return ResponseEntity.ok(orderTrackingService.getByInvoiceId(invoiceId));
    }
    @GetMapping("/late")
    public ResponseEntity<List<OrderTracking>> getLateOrders(){
        List<OrderTracking> lateOrders = orderTrackingService.getLateOrders();
        return ResponseEntity.ok(lateOrders);
    }

    @GetMapping("/statuses")
    public ResponseEntity<Status []> getAllStatus(){return ResponseEntity.ok(Status.values());
    }
}
