# Changelog

## [Unreleased]

### Added

- Spring Boot application with PostgreSQL, Flyway and Docker Compose for local development.
- Health endpoint at `GET /api/v1/health` reporting application and database status.
- Category management: create, list, get, update and delete unused categories.
- Product management: create, list, get, update, delete and activate or deactivate products.
- Supplier management: create, list, get, update and activate or deactivate suppliers.
- Stock entries and exits with movement history and protection against negative stock under concurrency.
- Movement history with filters by type, supplier, product and period.
- Low-stock query and reports: summary, shortages and movement totals per product.
- Pagination of all lists; product search, filters and sort.
- Production profile with JSON logs and without Swagger UI.
- 64 KiB limit for request bodies.
- Problem Details (RFC 9457) error responses with field-level validation messages.
- OpenAPI document at `/v3/api-docs` and Swagger UI.
