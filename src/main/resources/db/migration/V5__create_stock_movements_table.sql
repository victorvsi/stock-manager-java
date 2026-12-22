CREATE TABLE stock_movements (
    id          UUID           PRIMARY KEY,
    product_id  UUID           NOT NULL,
    supplier_id UUID,
    type        VARCHAR(10)    NOT NULL,
    quantity    NUMERIC(12, 3) NOT NULL,
    reason      VARCHAR(255)   NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL,
    CONSTRAINT fk_stock_movements_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE RESTRICT,
    CONSTRAINT fk_stock_movements_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id) ON DELETE RESTRICT,
    CONSTRAINT ck_stock_movements_type CHECK (type IN ('ENTRY', 'EXIT')),
    CONSTRAINT ck_stock_movements_quantity_positive CHECK (quantity > 0),
    CONSTRAINT ck_stock_movements_reason_not_blank CHECK (btrim(reason) <> ''),
    CONSTRAINT ck_stock_movements_supplier_only_on_entry CHECK (supplier_id IS NULL OR type = 'ENTRY')
);

CREATE INDEX idx_stock_movements_product_id_created_at ON stock_movements (product_id, created_at);
CREATE INDEX idx_stock_movements_supplier_id ON stock_movements (supplier_id);
