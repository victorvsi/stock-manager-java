CREATE TABLE suppliers (
    id         UUID         PRIMARY KEY,
    name       VARCHAR(150) NOT NULL,
    document   VARCHAR(20),
    email      VARCHAR(254),
    phone      VARCHAR(30),
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    version    BIGINT       NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_suppliers_document UNIQUE (document),
    CONSTRAINT ck_suppliers_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_suppliers_document_normalized CHECK (document ~ '^[A-Z0-9]+$')
);
