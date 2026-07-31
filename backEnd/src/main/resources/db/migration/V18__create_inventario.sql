CREATE TABLE inventario (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id),
    nombre VARCHAR(255) NOT NULL,
    descripcion TEXT,
    sku VARCHAR(100),
    costo_unitario NUMERIC(14,2) NOT NULL DEFAULT 0,
    precio_venta NUMERIC(14,2),
    cantidad NUMERIC(14,2) NOT NULL DEFAULT 0,
    stock_minimo NUMERIC(14,2),
    proveedor_id BIGINT REFERENCES proveedores(id),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX idx_inventario_tenant ON inventario(tenant_id);
CREATE INDEX idx_inventario_proveedor ON inventario(proveedor_id);
