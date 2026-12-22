# Changelog

## [Unreleased]

### Added

- Spring Boot application with PostgreSQL, Flyway and Docker Compose for local development.
- Health endpoint at `GET /api/v1/health` reporting application and database status.
- Category management: create, list, get, update and delete unused categories.
- Product management: create, list, get, update, delete and activate or deactivate products.
- Supplier management: create, list, get, update and activate or deactivate suppliers.
- Stock entries and exits with movement history and protection against negative stock under concurrency.
- Problem Details (RFC 9457) error responses with field-level validation messages.
- OpenAPI document at `/v3/api-docs` and Swagger UI.
