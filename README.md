<div align="center">

# Stock Manager

Inventory management REST API built with Java, Spring Boot and PostgreSQL, featuring product management, suppliers, stock movements and inventory validation.

[![Java](https://img.shields.io/badge/Java-21-0A84FF)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-0A84FF)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-0A84FF)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/license-MIT-0A84FF)](LICENSE)

</div>

## Overview

Stock Manager is a backend for small retail businesses that need to track products, suppliers and stock levels. Entries and exits are recorded as an immutable movement history, and the current balance of each product is kept consistent with that history inside a single database transaction.

The API covers categories, products, suppliers, stock movements, stock queries and basic reports. Planned work is listed in the [Roadmap](#roadmap).

## Features

- Category management with case-insensitive unique names; categories in use cannot be deleted.
- Product management with unique SKUs, units of measure, minimum stock and active status.
- Supplier management with optional unique document, contact data and active status; suppliers are deactivated, never deleted.
- Stock entries and exits that update the balance and record the movement atomically.
- Row locking on exits: simultaneous requests cannot take the stock below zero.
- New products start with zero stock; the balance changes only through stock movements.
- Products with movements cannot be deleted or change their unit.
- Low-stock detection for active products at or below their minimum.
- Movement history, general or per product, filtered by type, supplier and period.
- Reports: stock summary, shortages and movement totals per product.
- Paginated lists with a stable order; products can be searched, filtered and sorted.
- Quantities stored as exact decimals with three places; values with more decimals are rejected.
- Errors returned as Problem Details (RFC 9457) with field-level validation messages.
- OpenAPI document and Swagger UI.
- Health endpoint that reports application and database availability.
- Database schema managed by Flyway migrations; Hibernate only validates it.

## Tech stack

| Category | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2 (Spring Web MVC, Spring Data JPA, Bean Validation) |
| API documentation | springdoc-openapi 3.3 |
| Database | PostgreSQL 18, Flyway |
| Build | Maven (wrapper), Spotless, JaCoCo |
| Infrastructure | Docker Compose |
| Testing | JUnit 5, Mockito, Testcontainers |

## Architecture

A single Spring Boot application with one PostgreSQL database, organized in packages by feature. Each feature has its own controller, service, repository, entities and DTOs; services own transactions and business rules. Business rules are checked in the service and enforced again by database constraints.

See the [architecture documentation](docs/architecture/README.md), including the data model, and the [architecture decision records](docs/adr/README.md).

## Requirements

- JDK 21
- Docker with Compose v2
- Git

## Installation

```powershell
git clone https://github.com/victorvsi/stock-manager-java.git
cd stock-manager-java
Copy-Item .env.example .env
```

Edit `.env` and set `POSTGRES_PASSWORD`. Then start the database and the application:

```powershell
docker compose up -d --wait
.\mvnw.cmd spring-boot:run
```

`JAVA_HOME` must point to a JDK 21. See the [development guide](docs/development/README.md#selecting-jdk-21).

## Configuration

Variables are read from the environment or from `.env` in the project root.

| Variable | Description | Required | Default |
|---|---|---|---|
| `POSTGRES_PASSWORD` | Database password, used by Compose and by the application | Yes | — |
| `POSTGRES_DB` | Database name | No | `stock_manager` |
| `POSTGRES_USER` | Database user | No | `stock_manager` |
| `DB_HOST` | Database host used by the application | No | `localhost` |
| `DB_PORT` | Database port, published by Compose on `127.0.0.1` | No | `5432` |
| `SERVER_PORT` | HTTP port of the application | No | `8080` |
| `SPRING_PROFILES_ACTIVE` | `prod` for the production profile | No | none |

The `prod` profile writes logs as JSON, disables the OpenAPI document and Swagger UI, and also requires `DB_HOST`, `POSTGRES_DB` and `POSTGRES_USER`.

## Usage

With the application running, the API is documented interactively at `http://localhost:8080/swagger-ui/index.html`.

Create a category and a product:

```powershell
$category = Invoke-RestMethod -Method Post http://localhost:8080/api/v1/categories `
  -ContentType 'application/json' -Body '{"name": "Beverages"}'

Invoke-RestMethod -Method Post http://localhost:8080/api/v1/products -ContentType 'application/json' -Body @"
{"name": "Cola 350 ml", "sku": "cola-350", "unit": "UN", "minimumStock": 12, "categoryId": "$($category.id)"}
"@
```

```json
{
  "id": "e9a10a5f-6631-4cb4-94f3-ef41cd8fd771",
  "name": "Cola 350 ml",
  "description": null,
  "sku": "COLA-350",
  "unit": "UN",
  "currentStock": 0.000,
  "minimumStock": 12.000,
  "category": { "id": "e87c2f28-04b3-4a08-a39a-689a7a67fe11", "name": "Beverages" },
  "active": true,
  "createdAt": "2026-12-22T17:19:55.306737Z",
  "updatedAt": "2026-12-22T17:19:55.306737Z"
}
```

## API reference

All endpoints are under `/api/v1`. The OpenAPI document is served at `/v3/api-docs`.

| Method | Path | Description | Success | Errors |
|---|---|---|---|---|
| `POST` | `/categories` | Create a category | `201` | `400`, `409` duplicate name |
| `GET` | `/categories` | List categories by name | `200` | `400` |
| `GET` | `/categories/{id}` | Get a category | `200` | `404` |
| `PUT` | `/categories/{id}` | Update a category | `200` | `400`, `404`, `409` |
| `DELETE` | `/categories/{id}` | Delete an unused category | `204` | `404`, `409` category has products |
| `POST` | `/products` | Create a product with zero stock | `201` | `400`, `404` category, `409` duplicate SKU |
| `GET` | `/products` | List products, with search, filters and sort | `200` | `400` |
| `GET` | `/products/low-stock` | List active products at or below the minimum stock | `200` | `400` |
| `GET` | `/products/{id}` | Get a product | `200` | `404` |
| `PUT` | `/products/{id}` | Update product data, except stock and status | `200` | `400`, `404`, `409` |
| `PATCH` | `/products/{id}/status` | Activate or deactivate a product | `200` | `400`, `404`, `409` concurrent change |
| `DELETE` | `/products/{id}` | Delete a product without movements | `204` | `404`, `409` product has movements |
| `POST` | `/suppliers` | Create a supplier | `201` | `400`, `409` duplicate document |
| `GET` | `/suppliers` | List suppliers by name | `200` | `400` |
| `GET` | `/suppliers/{id}` | Get a supplier | `200` | `404` |
| `PUT` | `/suppliers/{id}` | Update supplier data, except status | `200` | `400`, `404`, `409` |
| `PATCH` | `/suppliers/{id}/status` | Activate or deactivate a supplier | `200` | `400`, `404` |
| `POST` | `/movements/entries` | Register a stock entry, with an optional supplier | `201` | `400`, `404`, `409` inactive product or supplier |
| `POST` | `/movements/exits` | Register a stock exit | `201` | `400`, `404`, `409` insufficient stock or inactive product |
| `GET` | `/movements` | List movements, newest first | `200` | `400` |
| `GET` | `/movements/{id}` | Get a movement | `200` | `404` |
| `GET` | `/products/{id}/movements` | List the movements of a product | `200` | `400`, `404` |
| `GET` | `/reports/summary` | Active and low-stock products, movements in the period, five lowest balances | `200` | `400` |
| `GET` | `/reports/low-stock` | Shortage of each low-stock product, largest first | `200` | `400` |
| `GET` | `/reports/movements` | Entry and exit totals per product in the period | `200` | `400` |
| `GET` | `/health` | Application and database status | `200` | `503` database unreachable |

### Query parameters

| Endpoints | Parameters |
|---|---|
| All lists, `/reports/low-stock`, `/reports/movements` | `page` (from 0), `size` (1 to 100, default 20) |
| `/products` | `search` (name or SKU), `categoryId`, `active`, `sort` (`NAME`, `SKU`, `STOCK`, `CREATED_AT`), `direction` (`ASC`, `DESC`) |
| `/movements`, `/products/{id}/movements` | `type` (`ENTRY`, `EXIT`), `supplierId`, `from`, `to`, `direction`; `/movements` also accepts `productId` |
| `/reports/summary`, `/reports/movements` | `from`, `to` |

`from` is inclusive and `to` is exclusive. Both require an offset, such as `2026-12-01T00:00:00-03:00` or `2026-12-01T03:00:00Z`; a `+` in the offset must be sent as `%2B`.

```bash
curl "http://localhost:8080/api/v1/movements?type=EXIT&from=2026-12-01T00:00:00-03:00&to=2027-01-01T00:00:00-03:00"
```

Paginated responses have the same structure:

```json
{ "items": [], "page": 0, "size": 20, "totalItems": 0, "totalPages": 0 }
```

### Identifiers and errors

SKUs are stored in uppercase and compared without regard to case. Units: `UN`, `KG`, `G`, `L`, `ML`, `M`, `M2`, `M3`, `CX`, `PCT`. Supplier documents are stored without punctuation, so `12.345.678/0001-90` and `12345678000190` are the same document. Error responses use Problem Details; see [error handling](docs/architecture/README.md#error-handling).

## Testing

```powershell
.\mvnw.cmd verify
```

| Type | Validates |
|---|---|
| Service unit tests (Mockito) | Business rules: uniqueness, normalization, initial stock, category checks |
| Controller tests (`@WebMvcTest`) | Request validation, status codes and Problem Details responses |
| Integration tests (Testcontainers) | Full application against PostgreSQL 18: migrations, constraints, query counts, rollback and simultaneous stock exits |

Docker must be running for the integration tests. The build also fails when the code is not formatted or when line or branch coverage is below 80%.

## Project structure

```text
src/main/java/com/victorvsi/stockmanager/
├── category/          controller, service, repository, entity, dto
├── product/           controller, service, repository, entity, dto
├── supplier/          controller, service, repository, entity, dto
├── movement/          controller, service, repository, entity, dto
├── report/            controller, service, repository, dto
├── health/            Health endpoint
└── common/            Exception handling, OpenAPI configuration, normalization helpers
src/main/resources/
├── application.yml
└── db/migration/      Flyway migrations
docs/
├── architecture/      Architecture, data model and error handling
├── adr/               Architecture decision records
└── development/       Development guide
compose.yaml           Local PostgreSQL
```

## Documentation

- [Architecture](docs/architecture/README.md)
- [Architecture decision records](docs/adr/README.md)
- [Development guide](docs/development/README.md)

## Roadmap

- [x] Project foundation: application, PostgreSQL, Flyway, Docker Compose, health endpoint
- [x] Categories and products
- [x] OpenAPI documentation
- [x] Suppliers
- [x] Stock entries and exits with transactional balance updates and concurrency control
- [x] Stock queries, low-stock detection and reports
- [x] Pagination and filters
- [x] Code formatting, coverage check and production profile
- [ ] Continuous integration
- [ ] Authentication and authorization

## Known limitations

- The API has no authentication or rate limiting.
- Supplier documents are not validated against CPF or CNPJ check digits.
- Product search scans the table; there is no text index.
- The figures in the stock summary come from separate queries, so a movement registered at the same moment may appear in only some of them.
- Concurrent updates are detected only within the server: the API does not expose versions or ETags, so a client can overwrite changes made after it last read a resource.
- No continuous integration workflow yet.

## License

Licensed under the [MIT License](LICENSE).

## Author

<div align="center">

[![VictorVSI on GitHub](https://img.shields.io/badge/GitHub-VictorVSI-0A84FF?logo=github&logoColor=white)](https://github.com/victorvsi)

</div>
