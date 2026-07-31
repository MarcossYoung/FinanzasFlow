package com.example.demo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "inventory_units", indexes = {
    @Index(columnList = "inventario_id"),
    @Index(columnList = "tenant_id, status")
})
public class InventoryUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    @JsonIgnore
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventario_id", nullable = false)
    @JsonIgnore
    private Inventario inventario;

    @Column(name = "serial", nullable = false)
    private String serial;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private InventoryUnitStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_line_item_id")
    @JsonIgnore
    private InvoiceLineItem invoiceLineItem;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "sold_at")
    private LocalDateTime soldAt;
}
