ALTER TABLE costos ADD COLUMN proveedor_id BIGINT REFERENCES proveedores(id);
CREATE INDEX idx_costos_proveedor ON costos(proveedor_id);
