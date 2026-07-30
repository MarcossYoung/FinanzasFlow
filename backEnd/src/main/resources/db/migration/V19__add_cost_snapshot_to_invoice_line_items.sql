ALTER TABLE invoice_line_items ADD COLUMN producto_id BIGINT REFERENCES inventario(id);
ALTER TABLE invoice_line_items ADD COLUMN costo_unitario_snapshot NUMERIC(14,2);
CREATE INDEX idx_invoice_line_items_producto ON invoice_line_items(producto_id);
