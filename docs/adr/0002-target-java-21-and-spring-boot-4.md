# 0002. Target Java 21 and Spring Boot 4.2

## Status

Accepted on 2026-12-22.

## Context

The project needs a supported Java LTS and a Spring Boot line that still receives open source updates. Support for Spring Boot 3.5 ended on 2026-06-30.

## Decision

Java 21 and Spring Boot 4.2. Maven Enforcer rejects any other JDK, so tests run on the target version.

## Alternatives

| Alternative | Reason for rejection |
|---|---|
| Spring Boot 3.5 | No longer receives open source updates |
| Java 25 | No feature needed by the project; Java 21 is still in LTS support |

## Consequences

- Builds use the same Java version on every machine and in CI.
- With another default JDK, `JAVA_HOME` must point to a JDK 21.
