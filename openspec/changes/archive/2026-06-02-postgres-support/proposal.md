# Proposal: PostgreSQL Support for Oracle Script CLI

## Intent

Add full PostgreSQL support without breaking Oracle flows. Users must be able to create either Oracle or PostgreSQL connections, validate the right fields per DB type, select PostgreSQL schemas before saving, and use metadata/query features against both providers.

## Scope

### In Scope

- Multi-database connection model with Oracle/PostgreSQL type, DB-specific URL/user/password rules, and protected storage compatibility.
- PostgreSQL schema discovery/selection with `public` as the default when appropriate.
- DB-specific metadata providers so `tables`, `describe`, and related commands work for both databases.
- JDBC packaging updates for pgJDBC and safe query/result execution across both DB types.

### Out of Scope

- New SQL editor features unrelated to database portability.
- Cross-database query translation or Oracle/PostgreSQL SQL normalization.

## Capabilities

### New Capabilities

- `postgres-database-support`: PostgreSQL connection creation, schema selection, metadata access, and runtime execution.

### Modified Capabilities

- `connection-persistence`: persist Oracle and PostgreSQL connections, including protected secrets, type-aware validation, and migration/default handling.
- `oracle-script-cli-core`: keep the CLI workflow lightweight while supporting DB-type selection and metadata commands for both providers.

## Approach

Introduce a connection type enum plus vendor-aware validation and provider abstraction. Keep one persisted connection format with sensible defaults for legacy Oracle records. For PostgreSQL, discover schemas at connect-time, let the user choose one or more before finalizing the connection, and pass the selected schema(s) into the session. Route metadata commands through DB-specific provider implementations instead of Oracle views/functions.

## Affected Areas

| Area                                                                               | Impact   | Description                                                 |
| ---------------------------------------------------------------------------------- | -------- | ----------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionConfig.java`   | Modified | Add connection type and PostgreSQL schema metadata.         |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionRegistry.java` | Modified | Validate, store, and protect Oracle/PostgreSQL connections. |
| `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java`    | Modified | Drive DB selection, schema selection, and metadata flows.   |
| `oracle-script-cli/pom.xml`                                                        | Modified | Add pgJDBC and preserve shaded-driver loading.              |

## Risks

| Risk                                        | Likelihood | Mitigation                                                             |
| ------------------------------------------- | ---------- | ---------------------------------------------------------------------- |
| Legacy Oracle profiles miss new fields      | Medium     | Default missing type/schema values and keep backward-compatible reads. |
| PostgreSQL metadata differs from Oracle     | High       | Isolate provider logic per DB and test both paths.                     |
| Shaded packaging drops JDBC service entries | Medium     | Verify driver service transformers in the final JAR.                   |

## Rollback Plan

Revert to Oracle-only behavior by disabling PostgreSQL provider selection, ignoring PostgreSQL schema fields in persisted configs, and removing pgJDBC packaging changes while preserving legacy Oracle storage reads.

## Dependencies

- PostgreSQL JDBC driver dependency and packaging support.
- Existing protected storage behavior for named connections.

## Success Criteria

- [ ] Users can create, validate, save, and reload Oracle or PostgreSQL connections.
- [ ] Metadata commands return correct results for both Oracle and PostgreSQL, including PostgreSQL schema selection with `public` defaulting.
