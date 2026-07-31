CREATE TABLE proveedores (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id),
    nombre VARCHAR(255) NOT NULL,
    cuit VARCHAR(50),
    contacto_nombre VARCHAR(255),
    telefono VARCHAR(50),
    email VARCHAR(255),
    condiciones_pago VARCHAR(255),
    notas TEXT,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_proveedores_tenant ON proveedores(tenant_id);
