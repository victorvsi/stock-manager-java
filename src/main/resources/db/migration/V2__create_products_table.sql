CREATE TABLE products (
    id            UUID           PRIMARY KEY,
    name          VARCHAR(150)   NOT NULL,
    description   VARCHAR(500),
    sku           VARCHAR(50)    NOT NULL,
    unit          VARCHAR(10)    NOT NULL,
    current_stock NUMERIC(12, 3) NOT NULL DEFAULT 0,
    minimum_stock NUMERIC(12, 3) NOT NULL,
    category_id   UUID           NOT NULL,
    active        BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ    NOT NULL,
    updated_at    TIMESTAMPTZ    NOT NULL,
    CONSTRAINT uk_products_sku UNIQUE (sku),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
    CONSTRAINT ck_products_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_products_sku_normalized CHECK (sku <> '' AND sku = upper(btrim(sku))),
    CONSTRAINT ck_products_unit CHECK (unit IN ('UN', 'KG', 'G', 'L', 'ML', 'M', 'M2', 'M3', 'CX', 'PCT')),
    CONSTRAINT ck_products_current_stock_non_negative CHECK (current_stock >= 0),
    CONSTRAINT ck_products_minimum_stock_non_negative CHECK (minimum_stock >= 0)
);

CREATE INDEX idx_products_category_id ON products (category_id);
