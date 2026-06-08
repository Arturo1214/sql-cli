# Design: PostgreSQL Test Hardening

## Technical Approach

Harden verification without changing CLI behavior. Extend the existing child-JVM smoke-test harness in `OracleScriptCliSmokeTest` to cover the two gaps: missing pgJDBC at runtime and PostgreSQL `init` without `--schemas` persisting `public`. Use explicit classpath construction and a test-only JDBC driver/stub so tests remain deterministic and do not require a live PostgreSQL server.

## Architecture Decisions

| Option                                                          | Tradeoff                                                           | Decision                                                                                                   |
| --------------------------------------------------------------- | ------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------- |
| Filter the smoke-test JVM classpath for the missing-driver case | More test helper code, but exercises the real runtime failure path | Use a `runCliWithClasspath(...)` helper and remove PostgreSQL driver entries by artifact/name pattern.     |
| Use a live PostgreSQL database for omitted-schema init          | Highest fidelity, but brittle and environment-dependent            | Reject. Use a test-only JDBC driver returning `ProxyJdbc` schema rows.                                     |
| Add production injection seam immediately                       | Reliable, but expands production surface for a test-only need      | Avoid initially. Add only a tiny driver-loading seam if the test-only driver cannot be made deterministic. |

## Data Flow

Missing driver:

    Smoke test ── filtered classpath ──> OracleScriptCli main
         └── init postgresql without schemas ──> JdbcConnectionFactory
                                      └── DriverManager: No suitable driver

Omitted schemas:

    Smoke test ── test JVM property/classpath ──> OracleScriptCli init
         └── JdbcConnectionFactory ──> test-only Driver ──> ProxyJdbc schemas
         └── SchemaDiscoveryService resolves public ──> ConfigStore persists schemas=public

## File Changes

| File                                                                                     | Action             | Description                                                                                                                          |
| ---------------------------------------------------------------------------------------- | ------------------ | ------------------------------------------------------------------------------------------------------------------------------------ |
| `oracle-script-cli/src/test/java/com/example/oraclescript/OracleScriptCliSmokeTest.java` | Modify             | Add missing-driver negative smoke test, omitted-schema persisted-`public` smoke test, classpath filtering, and JVM property support. |
| `oracle-script-cli/src/test/java/com/example/oraclescript/StubPostgresDriver.java`       | Create             | Test-only `java.sql.Driver` that accepts a stub PostgreSQL URL and returns a `ProxyJdbc` connection with `public` available.         |
| `oracle-script-cli/src/test/java/com/example/oraclescript/ProxyJdbc.java`                | Modify             | Reuse or minimally extend proxy behavior only if the driver needs additional `Connection`/`Statement` methods.                       |
| `oracle-script-cli/src/main/java/com/example/oraclescript/JdbcConnectionFactory.java`    | Modify if required | Optional minimal seam to load a driver class from a system property before `DriverManager.getConnection`.                            |

## Interfaces / Contracts

Test helper contract:

```java
private static ProcessResult runCli(List<String> jvmArgs, String classpath, String... args)
```

The missing-driver test builds classpath from `java.class.path`, excluding entries containing PostgreSQL driver markers such as `postgresql-` or `/org/postgresql/` while preserving `target/classes` and `target/test-classes`.

The stub driver accepts only a clearly test-owned URL, e.g. `jdbc:postgresql://oracle-script-cli-stub/app`, and returns schemas `app`, `public`, `reporting` for `information_schema.schemata`.

## Testing Strategy

| Layer | What to Test                                    | Approach                                                                                                                                 |
| ----- | ----------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| Unit  | Schema selection still prefers `public`         | Existing `SchemaDiscoveryServiceTest` remains sufficient unless stub changes expose a gap.                                               |
| Smoke | Missing pgJDBC failure is clear                 | Child JVM with filtered classpath asserts exit code `2`, `No suitable driver`, and no password leak.                                     |
| Smoke | PostgreSQL init persists omitted schema default | Child JVM with stub driver runs `init --type postgresql` without `--schemas`, then asserts saved `type=POSTGRESQL` and `schemas=public`. |

## Migration / Rollout

No migration required. This is a test-hardening slice; production behavior should remain unchanged unless the optional driver-loading seam is needed.

## Open Questions

- [ ] Confirm whether the test-only driver is deterministic enough under Surefire classpath ordering; if not, apply the minimal `JdbcConnectionFactory` driver-loading seam.
