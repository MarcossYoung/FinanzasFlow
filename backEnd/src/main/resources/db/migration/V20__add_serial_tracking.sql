ALTER TABLE inventario ADD COLUMN serial_tracked BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE inventory_units (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id),
    inventario_id BIGINT NOT NULL REFERENCES inventario(id),
    serial VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_STOCK',
    invoice_line_item_id BIGINT REFERENCES invoice_line_items(id) ON DELETE SET NULL,
    created_at TIMESTAMP DEFAULT NOW(),
    sold_at TIMESTAMP,
    CONSTRAINT uq_inventory_units_tenant_serial UNIQUE (tenant_id, serial)
);

CREATE INDEX idx_inventory_units_inventario ON inventory_units(inventario_id);
CREATE INDEX idx_inventory_units_tenant_status ON inventory_units(tenant_id, status);
CREATE INDEX idx_inventory_units_invoice_line_item ON inventory_units(invoice_line_item_id);
