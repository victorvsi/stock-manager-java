# 0002. Target Java 21 and Spring Boot 4.2

## Status

Accepted on 2026-12-22.

## Context

The project needs a supported Java LTS release and a Spring Boot line that still receives open source updates. Spring Boot 3.5, the last 3.x line, reached the end of its open source support on 2026-06-30. Development machines may have a newer JDK installed as the default.

## Decision

- Java 21 LTS, enforced by `maven-enforcer-plugin` with the range `[21,22)`: a build on any other JDK fails at the `validate` phase.
- Spring Boot 4.2.1 through `spring-boot-starter-parent`, which manages the versions of Spring Framework 7, Hibernate, Flyway, the PostgreSQL driver, JUnit, Mockito and Testcontainers.
- Maven through the Maven Wrapper (`mvnw`, `mvnw.cmd`), so no local Maven installation is required.
- PostgreSQL 18, with the same image tag (`postgres:18-alpine`) in `compose.yaml` and in the Testcontainers configuration.

## Alternatives

| Alternative | Reason for rejection |
|---|---|
| Spring Boot 3.5 | No longer receives open source updates |
| Java 25 LTS | Not chosen; Java 21 is supported by Spring Boot 4 and remains in LTS support |
| Compile with `--release 21` on any newer JDK | Tests would run on a different runtime than the target |

## Consequences

- Builds behave the same on every machine and in CI, since the JDK major version is checked.
- Developers with another default JDK must point `JAVA_HOME` to a JDK 21 before running Maven.
- Spring Boot 4 moved several test annotations to new packages (for example `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`), and much existing material still shows Spring Boot 3 imports.
