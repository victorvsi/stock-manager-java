# Architecture

## Overview

Stock Manager is a single Spring Boot application backed by one PostgreSQL database ([ADR 0001](../adr/0001-use-a-modular-monolith.md)). Code is grouped by feature under `com.victorvsi.stockmanager`:

| Package | Responsibility |
|---|---|
| `category` | Product categories |
| `product` | Products, units, status |
| `supplier` | Suppliers and their status |
| `movement` | Stock entries and exits |
| `report` | Read-only stock and movement reports |
| `health` | Application and database health |
| `common` | Error handling, OpenAPI configuration, request body limit, pagination, periods, quantity and text normalization |

Dependencies between features point in one direction: `report` depends on `product` and `movement`, `movement` depends on `product` and `supplier`, and `product` depends on `category`, never the opposite.

## Layers

| Layer | Responsibility |
|---|---|
| Controller | HTTP mapping, request validation with Bean Validation, status codes |
| Service | Business rules and transaction boundaries (`@Transactional`) |
| Repository | Data access with Spring Data JPA |
| Entity | Persistent model; state changes go through entity methods, without public setters |
| DTO | Request and response records; entities are never serialized |

Services return DTOs, built inside the transaction. `spring.jpa.open-in-view` is disabled, so no lazy association is loaded after the service returns.

## Request flow

```mermaid
sequenceDiagram
    participant C as Client
    participant Ctl as ProductController
    participant S as ProductService
    participant R as Repositories
    participant DB as PostgreSQL

    C->>Ctl: POST /api/v1/products
    Ctl->>Ctl: Bean Validation (400 on failure)
    Ctl->>S: create(request)
    S->>R: existsBySku, findById(category)
    R->>DB: SELECT
    S->>S: Business rules (409 / 404 on failure)
    S->>R: saveAndFlush(product)
    R->>DB: INSERT
    S-->>Ctl: ProductResponse
    Ctl-->>C: 201 Created + Location
```

## Stock movements

Each movement is one transaction. The product row stays locked from the first read until the commit, so simultaneous movements of the same product are applied one at a time ([ADR 0004](../adr/0004-lock-the-product-row-during-stock-movements.md)).

```mermaid
sequenceDiagram
    participant A as Exit of 7
    participant DB as Product (stock 10)
    participant B as Exit of 7

    A->>DB: SELECT ... FOR UPDATE
    B->>DB: SELECT ... FOR UPDATE
    Note over B,DB: waits for the lock
    A->>DB: UPDATE stock = 3, INSERT movement
    A->>DB: COMMIT
    DB-->>B: stock 3
    Note over B: 409 Insufficient stock, rollback
```

Movements have no update or delete operation. A mistake is corrected with a new movement in the opposite direction.

## Queries and reports

- Lists use offset pagination with at most 100 items. Every order ends with the `id`, so records with equal values are neither repeated nor skipped between pages.
- Optional filters are JPA specifications; only the informed ones reach the SQL.
- Lists fetch the related records they return in the same query. Reports select only the reported columns and do not load entities.
- Periods are half-open (`from` inclusive, `to` exclusive) and require an explicit offset, so results do not depend on the server time zone.
- Quantities are totalled per product, never across products, because units differ.
- `idx_stock_movements_created_at_id` supports the general history, and `idx_stock_movements_product_id_created_at` the history of a product.

## Data model

The schema is created only by Flyway migrations in `src/main/resources/db/migration`. Hibernate validates the entities against it at startup.

```mermaid
erDiagram
    categories ||--o{ products : "classifies"
    products ||--o{ stock_movements : "has history"
    suppliers |o--o{ stock_movements : "supplies entries"

    categories {
        uuid id PK
        varchar(100) name "unique, case-insensitive"
        varchar(255) description
        timestamptz created_at
        timestamptz updated_at
    }

    products {
        uuid id PK
        varchar(150) name
        varchar(500) description
        varchar(50) sku "unique, uppercase"
        varchar(10) unit "UN KG G L ML M M2 M3 CX PCT"
        numeric current_stock "(12,3), >= 0, starts at 0"
        numeric minimum_stock "(12,3), >= 0"
        uuid category_id FK "ON DELETE RESTRICT"
        boolean active
        bigint version "optimistic lock"
        timestamptz created_at
        timestamptz updated_at
    }

    stock_movements {
        uuid id PK
        uuid product_id FK "ON DELETE RESTRICT"
        uuid supplier_id FK "optional, entries only, ON DELETE RESTRICT"
        varchar(10) type "ENTRY EXIT"
        numeric quantity "(12,3), > 0"
        varchar(255) reason
        timestamptz created_at
    }

    suppliers {
        uuid id PK
        varchar(150) name
        varchar(20) document "unique when present, letters and digits only"
        varchar(254) email
        varchar(30) phone
        boolean active
        bigint version "optimistic lock"
        timestamptz created_at
        timestamptz updated_at
    }
```

Rules are enforced in the service, for clear error messages, and again in the database, for concurrent requests and direct writes:

| Rule | Service | Database |
|---|---|---|
| Unique SKU | `existsBySku` check | `uk_products_sku` |
| Unique category name, ignoring case | `existsByNameIgnoreCase` check | unique index on `lower(name)` |
| Unique supplier document, when present | `existsByDocument` check | `uk_suppliers_document` |
| Category in use cannot be deleted | `hasProducts` check | foreign key with `ON DELETE RESTRICT` |
| Product with movements cannot be deleted | `hasMovements` check | foreign key with `ON DELETE RESTRICT` |
| Unit cannot change after the first movement | `hasMovements` check | none; the `version` check covers concurrent movements |
| Inactive supplier rejected on entries | status check under a shared row lock | none |
| Non-negative stock | `Product.removeStock` under a row lock | `ck_products_current_stock_non_negative` |
| Positive movement quantity | request validation and `Product` | `ck_stock_movements_quantity_positive` |

Hibernate writes every column on update. The `version` column of products and suppliers makes a write based on stale data fail instead of overwriting a concurrent change, including the stock balance.

Quantities use `NUMERIC(12,3)` and `BigDecimal` ([ADR 0003](../adr/0003-store-quantities-as-numeric-with-three-decimals.md)). Timestamps are `Instant` in Java and `TIMESTAMPTZ` in PostgreSQL, written in UTC.

## Error handling

`GlobalExceptionHandler` returns every error as Problem Details ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)) with content type `application/problem+json`.

| Status | Cause |
|---|---|
| `400` | Invalid field, malformed JSON, unknown or numeric enum value, invalid UUID |
| `404` | Resource in the path, or a referenced category, product or supplier, does not exist |
| `405` | Method not supported by the resource, such as `DELETE` on a supplier |
| `409` | Business rule violation, concurrent modification of the same product or supplier, or a database constraint rejected a concurrent write |
| `413` | Request body larger than 64 KiB |
| `500` | Unexpected error; details are logged, never returned |

Validation errors list each invalid field:

```json
{
  "detail": "One or more fields are invalid.",
  "status": 400,
  "title": "Invalid request",
  "errors": [
    { "field": "minimumStock", "message": "must be greater than or equal to 0" }
  ]
}
```

Messages are always in English: the locale is fixed and does not follow `Accept-Language`.

## HTTP limits

| Limit | Value | Defined in |
|---|---|---|
| Request body | 64 KiB, also for chunked requests | `RequestBodyLimitFilter` |
| Idle time while receiving a request | 10 s | `server.tomcat.connection-timeout` |
| Page size | 100 items | `PageQuery` |

## Profiles

| Profile | Logs | OpenAPI and Swagger UI | Database variables |
|---|---|---|---|
| default | Text | Enabled | Local defaults, except the password |
| `prod` | JSON in Elastic Common Schema format | Disabled | No defaults, except the port |

[Back to README](../../README.md)
