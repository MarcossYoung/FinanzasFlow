package com.example.demo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "proveedores")
public class Proveedor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    @JsonIgnore
    private Tenant tenant;

    private String nombre;
    private String cuit;

    @Column(name = "contacto_nombre")
    private String contactoNombre;

    private String telefono;
    private String email;

    @Column(name = "condiciones_pago")
    private String condicionesPago;

    private String notas;
    private Boolean activo;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
