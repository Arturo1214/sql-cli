# Design: PostgreSQL Support for Oracle Script CLI

## Technical Approach

Evolve the standalone Java 8 Maven CLI from Oracle-only behavior to explicit multi-database behavior while preserving the existing one-shot commands, properties storage, protected secrets, safety guard, and table renderer. `ConnectionConfig` becomes the single persisted profile model with a `DatabaseType` and optional PostgreSQL schemas. `OracleScriptCli` keeps command dispatch but routes metadata SQL through database-specific providers; `SqlScriptRunner` opens connections through a small connection factory so PostgreSQL can apply `currentSchema` before execution.

## Architecture Decisions

| Decision           | Choice                                                                                             | Alternatives considered                   | Rationale                                                                                              |
| ------------------ | -------------------------------------------------------------------------------------------------- | ----------------------------------------- | ------------------------------------------------------------------------------------------------------ |
| Connection model   | Add `DatabaseType` plus schema list to `ConnectionConfig`                                          | Separate Oracle/PostgreSQL config classes | Smallest compatible change for existing `ConfigStore`/`ConnectionRegistry` properties files.           |
| Legacy defaults    | Missing `type` means `ORACLE`; missing schemas means empty, or PostgreSQL `public` after discovery | Rewrite all profiles eagerly              | Lazy defaults keep old Oracle profiles usable and avoid unsafe storage migrations.                     |
| Metadata           | Introduce `MetadataProvider` with `OracleMetadataProvider` and `PostgresMetadataProvider`          | Keep SQL builders in `OracleScriptCli`    | Current helpers use Oracle views/functions; provider routing isolates vendor SQL and makes tests pure. |
| PostgreSQL schemas | Discover via JDBC metadata/query, store selected schemas, apply comma-separated `currentSchema`    | Require fully qualified table names       | Selected search path preserves lightweight CLI commands and supports multi-schema workflows.           |
| Packaging          | Add pgJDBC and shade `ServicesResourceTransformer`                                                 | Rely on manual driver classpath           | The executable JAR must work for both drivers after packaging.                                         |

## Data Flow

    OracleScriptCli/ParsedArgs
      ├─ ConfigStore / ConnectionRegistry ──→ ConnectionConfig(type, url, user, secret, schemas)
      ├─ SchemaDiscoveryService ───────────→ selected PostgreSQL schemas
      ├─ MetadataProviderFactory ──────────→ OracleMetadataProvider | PostgresMetadataProvider
      └─ SqlScriptRunner ──→ JdbcConnectionFactory ──→ DriverManager + currentSchema
                            └─ SqlConsoleRenderer / CSV

## File Changes

| File                                                                                   | Action        | Description                                                                                                                                                   |
| -------------------------------------------------------------------------------------- | ------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/DatabaseType.java`           | Create        | Enum for `ORACLE` and `POSTGRESQL`, including URL prefix validation.                                                                                          |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionConfig.java`       | Modify        | Add type and immutable schema list; keep constructor overload defaulting legacy calls to Oracle.                                                              |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConfigStore.java`            | Modify        | Read/write `type` and `schemas`; default missing `type` to Oracle.                                                                                            |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionRegistry.java`     | Modify        | Persist type/schemas, validate DB-specific URLs, and include type/schema summary without secrets.                                                             |
| `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java`        | Modify        | Parse DB type/schema flags for `init`; route metadata commands through providers.                                                                             |
| `oracle-script-cli/src/main/java/com/example/oraclescript/SchemaDiscoveryService.java` | Create        | Lists PostgreSQL schemas and resolves default `public` when no explicit selection exists.                                                                     |
| `oracle-script-cli/src/main/java/com/example/oraclescript/JdbcConnectionFactory.java`  | Create        | Opens JDBC connections and applies PostgreSQL `currentSchema`.                                                                                                |
| `oracle-script-cli/src/main/java/com/example/oraclescript/MetadataProvider*.java`      | Create        | Provider contract plus Oracle/PostgreSQL implementations for `tables`, `search`, `sample`, `describe`, details, indexes, constraints, FK, count, and explain. |
| `oracle-script-cli/src/main/java/com/example/oraclescript/SqlScriptRunner.java`        | Modify        | Use `JdbcConnectionFactory`; keep statement splitting, rollback, rendering, and CSV behavior.                                                                 |
| `oracle-script-cli/pom.xml`                                                            | Modify        | Add `org.postgresql:postgresql` Java-8-compatible driver and shade service transformer.                                                                       |
| `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java`                  | Modify/Create | Add unit/smoke coverage for model defaults, validation, provider SQL, schema discovery, runner factory seam, and packaging help.                              |
| `oracle-script-cli/README.md`                                                          | Modify        | Document Oracle/PostgreSQL profiles, schema selection, defaults, and packaged driver behavior.                                                                |

## Interfaces / Contracts

```java
enum DatabaseType {
  ORACLE,
  POSTGRESQL,
}

interface MetadataProvider {
  String tables(String filter);
  String describe(String tableName);
  String sample(String tableName, int limit);
}

```

Persisted properties: `type=ORACLE|POSTGRESQL`, `jdbcUrl`, `username`, protected `password`, and optional comma-separated `schemas` for PostgreSQL only.

## Testing Strategy

| Layer       | What to Test                                                                                                      | Approach                                                                                 |
| ----------- | ----------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------- |
| Unit        | Type defaults, URL validation, protected persistence, provider SQL, schema defaulting, safety guard compatibility | JUnit 4 tests without live DB.                                                           |
| Integration | JDBC factory applies PostgreSQL schemas and packaged drivers load                                                 | Use DriverManager/driver-class smoke where possible; live DB optional unless configured. |
| E2E         | CLI help/init/validate metadata routing stays discoverable                                                        | Process-level smoke tests like existing `OracleScriptCliSmokeTest`.                      |

## Migration / Rollout

No eager migration required. Existing `.oracle-script-cli*.properties` and registry profiles without `type` load as Oracle. New saves write `type`; Oracle ignores `schemas`. PostgreSQL profiles with no stored schema run discovery and choose `public` when available.

## Open Questions

- [ ] Whether `init` should support non-interactive `--schemas a,b` only, or also an interactive selection prompt after discovery.
