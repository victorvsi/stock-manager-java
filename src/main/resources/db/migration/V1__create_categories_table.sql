CREATE TABLE categories (
    id          UUID         PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_categories_name_not_blank CHECK (btrim(name) <> '')
);

CREATE UNIQUE INDEX uk_categories_name_lower ON categories (lower(name));
