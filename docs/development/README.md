# Development guide

Commands are written for PowerShell 7 on Windows. On Linux or macOS, use `./mvnw` instead of `.\mvnw.cmd` and `export` instead of `$env:`.

## Prerequisites

- JDK 21. The build fails on any other major version.
- Docker with Compose v2, for the local database and for integration tests.
- Git.

Maven does not need to be installed: the Maven Wrapper downloads it on first use.

## Selecting JDK 21

Maven runs on the JDK in `JAVA_HOME`. If another JDK is the system default, set `JAVA_HOME` for the current terminal session only:

```powershell
$env:JAVA_HOME = "<path-to-jdk-21>"
.\mvnw.cmd -v
```

The output must show `Java version: 21`. With another version, the build stops with `Build with JDK 21`.

## Local environment

```powershell
Copy-Item .env.example .env
# Edit .env and set POSTGRES_PASSWORD.
docker compose up -d --wait
.\mvnw.cmd spring-boot:run
```

`.env` is read by Docker Compose and by the application, through `spring.config.import`. Environment variables set in the shell take precedence over the file.

The application reads `.env` as a Java properties file, so values must not contain quotes, inline comments, backslashes, `$` or non-ASCII characters. Docker Compose accepts these, which makes the database and the application disagree on the password.

If startup fails with `password authentication failed`, check that `POSTGRES_PASSWORD` is set in `.env` or in the shell: when it is missing, the application sends the literal text `${POSTGRES_PASSWORD}` as the password.

The database is published on `127.0.0.1` only. Data persists in the `stock-manager_db-data` volume.

| Task | Command |
|---|---|
| Stop the database, keep data | `docker compose stop` |
| Remove the container, keep data | `docker compose down` |
| Remove the container and all data | `docker compose down -v` |

## Database migrations

Flyway applies the SQL files in `src/main/resources/db/migration` at startup, in version order. Hibernate runs with `ddl-auto: validate`: it never changes the schema and fails at startup if the entities do not match it.

- Name files `V<version>__<description>.sql`, for example `V1__create_category_table.sql`.
- Never edit a migration that has been applied; add a new one.

## Tests

```powershell
.\mvnw.cmd verify
```

| Type | Scope | Database |
|---|---|---|
| Web slice (`@WebMvcTest`) | One controller with mocked dependencies | None |
| Integration (`@SpringBootTest`) | Full application context, Flyway included | PostgreSQL 18 started by Testcontainers |

Integration tests need a running Docker engine. Testcontainers starts and removes its own containers; the Compose database is not used.

Mockito is loaded as a Java agent by Surefire, configured in `pom.xml`.

## Formatting and coverage

`verify` checks both; `spotless:apply` formats the code with Palantir Java Format.

```powershell
.\mvnw.cmd spotless:apply
```

JaCoCo writes the coverage report to `target/site/jacoco/index.html`. The build fails when total line or branch coverage is below 80%.

## Continuous integration

`.github/workflows/ci.yml` runs `spotless:check` and `verify` on JDK 21 for every pull request and every push to `main`. The integration tests use the Docker engine of the runner.

[Back to README](../../README.md)
