package com.example.demo.dto;

import com.example.demo.model.Proveedor;

public record ProveedorResponse(
        Long id,
        Long tenantId,
        String nombre,
        String cuit,
        String contactoNombre,
        String telefono,
        String email,
        String condicionesPago,
        String notas,
        Boolean activo
) {
    public static ProveedorResponse from(Proveedor p) {
        return new ProveedorResponse(
                p.getId(),
                p.getTenant() != null ? p.getTenant().getId() : null,
                p.getNombre(),
                p.getCuit(),
                p.getContactoNombre(),
                p.getTelefono(),
                p.getEmail(),
                p.getCondicionesPago(),
                p.getNotas(),
                p.getActivo()
        );
    }
}
