# 0001. Use a modular monolith organized by feature

## Status

Accepted on 2026-12-22.

## Context

The API serves a single small business with one database. A stock movement must update the balance and the history in the same transaction, and no module needs to scale or be deployed on its own.

## Decision

One Spring Boot application, with packages by feature (`category`, `product`, `supplier`, `movement`, `report`). Each feature has its own controller, service, repository, entities and DTOs. Shared code lives in `common`.

## Alternatives

| Alternative | Reason for rejection |
|---|---|
| Packages by layer | Each feature ends up spread across the whole tree |
| Microservices | Stock updates would need distributed transactions |
| Hexagonal architecture | Interfaces and mappers with a single implementation each |

## Consequences

- Balance and history share a local transaction.
- There is one artifact to build, test and run.
- The build does not enforce the boundaries between features.
