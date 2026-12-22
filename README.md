<div align="center">

# Stock Manager

Inventory management REST API built with Java, Spring Boot and PostgreSQL, featuring product management, suppliers, stock movements and inventory validation.

[![Java](https://img.shields.io/badge/Java-21-0A84FF)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-0A84FF)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-0A84FF)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/license-MIT-0A84FF)](LICENSE)

</div>

## Overview

Stock Manager is a backend for small retail businesses that need to track products, suppliers and stock levels. Entries and exits will be recorded as an immutable movement history, and the current balance of each product will be kept consistent with that history inside a single database transaction.

The project is in its foundation stage: the application, database connection, Flyway and local environment are configured, and the business modules are listed in the [Roadmap](#roadmap). The first migrations arrive with the first module.

## Features

- Health endpoint that reports application and database availability.
- Database schema managed by Flyway migrations; Hibernate only validates it.
- Local PostgreSQL through Docker Compose, configured from a `.env` file.
- Integration tests against a real PostgreSQL instance with Testcontainers.

## Tech stack

| Category | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2 (Spring Web MVC, Spring Data JPA, Bean Validation) |
| Database | PostgreSQL 18, Flyway |
| Build | Maven (wrapper) |
| Infrastructure | Docker Compose |
| Testing | JUnit 5, Mockito, Testcontainers |

## Architecture

A single Spring Boot application with one PostgreSQL database, organized in packages by feature. Each business feature gets its own package with controller, service, repository, entities and DTOs; services own transactions and business rules.

See the [architecture decision records](docs/adr/README.md).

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

## Usage

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/health
```

```json
{ "status": "UP", "database": "UP" }
```

## API reference

| Method | Path | Description | Responses |
|---|---|---|---|
| `GET` | `/api/v1/health` | Application and database status | `200` database reachable, `503` database unreachable |

## Testing

```powershell
.\mvnw.cmd verify
```

Runs controller tests with mocked dependencies and an integration test that starts the full application against PostgreSQL in a Testcontainers container. Docker must be running.

## Project structure

```text
src/
├── main/
│   ├── java/com/victorvsi/stockmanager/
│   │   ├── StockManagerApplication.java
│   │   └── health/                 Health endpoint
│   └── resources/
│       └── application.yml
└── test/java/com/victorvsi/stockmanager/
docs/
├── adr/                            Architecture decision records
└── development/                    Development guide
compose.yaml                        Local PostgreSQL
```

## Documentation

- [Architecture decision records](docs/adr/README.md)
- [Development guide](docs/development/README.md)

## Roadmap

- [x] Project foundation: application, PostgreSQL, Flyway, Docker Compose, health endpoint
- [ ] Categories and products
- [ ] Suppliers
- [ ] Stock entries and exits with transactional balance updates and concurrency control
- [ ] Stock queries and reports
- [ ] Code formatting, coverage and CI
- [ ] OpenAPI documentation

## Known limitations

- No business features are implemented yet.
- No continuous integration workflow yet.

## License

Licensed under the [MIT License](LICENSE).

## Author

**VictorVSI**

[GitHub](https://github.com/victorvsi)
