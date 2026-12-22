# 0001. Use a modular monolith organized by feature

## Status

Accepted on 2026-12-22.

## Context

The API manages categories, products, suppliers, stock movements and reports for a single small business. Stock movements must update the product balance and the movement history in one database transaction. There is one team, one database and no independent scaling or deployment requirement per module.

## Decision

Build a single Spring Boot application with one PostgreSQL database. Code is organized in packages by feature (`category`, `product`, `supplier`, `movement`, `report`), each holding its own controller, service, repository, entities and DTOs (data transfer objects). Cross-cutting code (error handling, configuration) lives in `common`. Subpackages are created only when a feature has classes to put in them.

## Alternatives

| Alternative | Reason for rejection |
|---|---|
| Packages by layer (`controller`, `service`, `repository`) | Each feature is spread across the whole tree; module boundaries are invisible |
| Microservices | Stock updates would need distributed transactions; operational cost without a scaling need |
| Clean or hexagonal architecture with ports and adapters | Interfaces and mapping layers with a single implementation each; more code than the domain requires |

## Consequences

- Balance update and movement record share one local ACID transaction.
- One artifact to build, test and run.
- Boundaries between features depend on discipline, not on the build: nothing prevents a service from reaching into another feature's repository.
- Extracting a module into a separate service later would require replacing in-process calls and shared transactions.
