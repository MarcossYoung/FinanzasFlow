package com.example.demo.dto;

public record ProveedorCreateRequest(
        String nombre,
        String cuit,
        String contactoNombre,
        String telefono,
        String email,
        String condicionesPago,
        String notas
) {
}
