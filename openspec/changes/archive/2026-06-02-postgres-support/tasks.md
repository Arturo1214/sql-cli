# Tasks: PostgreSQL Support for Oracle Script CLI

## Review Workload Forecast

| Field                   | Value                                                                                  |
| ----------------------- | -------------------------------------------------------------------------------------- |
| Estimated changed lines | 550-800                                                                                |
| 400-line budget risk    | High                                                                                   |
| Chained PRs recommended | Yes                                                                                    |
| Suggested split         | PR 1 model/persistence → PR 2 PostgreSQL metadata/runtime → PR 3 CLI/docs/verification |
| Delivery strategy       | ask-on-risk                                                                            |
| Chain strategy          | stacked-to-main                                                                        |

Decision needed before apply: Yes
Chained PRs recommended: Yes
Chain strategy: stacked-to-main
400-line budget risk: High

### Suggested Work Units

| Unit | Goal                                                              | Likely PR | Notes                                            |
| ---- | ----------------------------------------------------------------- | --------- | ------------------------------------------------ |
| 1    | DB type model, Maven driver setup, persistence migration/defaults | PR 1      | Test-first; no CLI behavior dependency.          |
| 2    | Schema discovery, connection factory, metadata providers          | PR 2      | Depends on PR 1; provider SQL and runtime seams. |
| 3    | CLI command wiring, docs, smoke verification                      | PR 3      | Depends on PR 2; user-visible completion.        |

## Phase 1: Foundation / RED Tests

- [x] 1.1 Add failing `DatabaseTypeTest` for Oracle/PostgreSQL URL prefix validation and legacy Oracle defaulting.
- [x] 1.2 Add failing `ConnectionRegistryTest`/`ConfigStoreTest` cases for `type`, comma-separated `schemas`, protected secrets, and legacy missing fields.
- [x] 1.3 Add failing Maven/package smoke assertion in `OracleScriptCliSmokeTest` or build docs test for PostgreSQL driver availability.

## Phase 2: Model, Packaging, Persistence / GREEN

- [x] 2.1 Create `oracle-script-cli/src/main/java/com/example/oraclescript/DatabaseType.java` with `ORACLE`, `POSTGRESQL`, parsing, default, and URL validation helpers.
- [x] 2.2 Modify `ConnectionConfig.java` to store `DatabaseType` and immutable schemas while preserving Oracle-compatible constructors.
- [x] 2.3 Modify `ConfigStore.java` and `ConnectionRegistry.java` to read/write type/schemas, default legacy profiles to Oracle, and validate DB-specific URLs.
- [x] 2.4 Modify `oracle-script-cli/pom.xml` to add Java-8-compatible pgJDBC and shade `ServicesResourceTransformer`.

## Phase 3: PostgreSQL Runtime and Metadata / RED-GREEN

- [x] 3.1 Add failing `SchemaDiscoveryServiceTest` for schema listing, explicit selections, and `public` defaulting.
- [x] 3.2 Create `SchemaDiscoveryService.java` and `JdbcConnectionFactory.java`; apply PostgreSQL `currentSchema` before `SqlScriptRunner` execution.
- [x] 3.3 Add failing `MetadataProviderTest` coverage for Oracle/PostgreSQL `tables`, `describe`, `sample`, details, indexes, constraints, FK, count, and explain SQL.
- [x] 3.4 Create `MetadataProvider.java`, `MetadataProviderFactory.java`, `OracleMetadataProvider.java`, and `PostgresMetadataProvider.java`; move Oracle SQL out of `OracleScriptCli.java`.
- [x] 3.5 Modify `SqlScriptRunner.java` to use `JdbcConnectionFactory` while preserving statement splitting, rollback, CSV, rendering, and `SafetyGuard` behavior.

## Phase 4: CLI Wiring / Integration

- [x] 4.1 Add failing CLI tests for `init` DB type/schema flags, PostgreSQL `tables`, Oracle `describe`, and clear validation errors.
- [x] 4.2 Modify `OracleScriptCli.java` to parse DB type/schema input, run PostgreSQL schema discovery/defaulting, and route metadata commands through providers.
- [x] 4.3 Keep query/render/destructive-confirmation flows database-compatible; extend `SafetyGuardTest` and renderer tests only where behavior changes.

## Phase 5: Docs and Verification

- [x] 5.1 Update `oracle-script-cli/README.md` with Oracle/PostgreSQL profiles, schema selection/defaults, metadata commands, and packaged driver behavior.
- [x] 5.2 Run `mvn test` and `mvn package` in `oracle-script-cli`; verify specs for connection persistence, PostgreSQL support, and core CLI scenarios.
