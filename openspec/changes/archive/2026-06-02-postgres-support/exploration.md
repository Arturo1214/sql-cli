## Exploration: PostgreSQL support for `oracle-script-cli`

### Current State

`oracle-script-cli` is still an Oracle-first Java 8 Maven CLI. Connection state is a simple `ConnectionConfig` with `jdbcUrl`, `username`, and `password`; `ConfigStore` persists legacy plain-text profiles, while `ConnectionRegistry` protects passwords for named profiles. Runtime execution always opens JDBC with `DriverManager.getConnection(url, user, password)`, and the CLI’s metadata commands are hard-coded to Oracle views/functions (`USER_TABLES`, `USER_TAB_COLUMNS`, `ROWNUM`, `DBMS_XPLAN`, `USER_CONSTRAINTS`, etc.).

### Affected Areas

- `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionConfig.java` — needs a database type and PostgreSQL schema selection, not just URL/user/password.
- `oracle-script-cli/src/main/java/com/example/oraclescript/ConfigStore.java` — legacy config format must remain readable while new fields are added.
- `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionRegistry.java` — named connection storage/validation must become vendor-aware and keep secrets protected.
- `oracle-script-cli/src/main/java/com/example/oraclescript/SqlScriptRunner.java` — connection creation must support PostgreSQL session schema settings.
- `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` — init/validate/connections/workspace flows need DB-type branching and schema selection.
- `oracle-script-cli/pom.xml` — add pgJDBC and verify shaded JAR service loading still works.
- `oracle-script-cli/README.md` — user-facing connection and schema workflow needs to be documented.

### Approaches

1. **Extend the existing connection model** — add a connection type enum plus optional schema list, keep one config format, and derive JDBC validation/connection properties from type.

   - Pros: smallest surface-area change, preserves current persistence paths, easier migration from Oracle-only configs.
   - Cons: `ConnectionConfig` becomes multi-purpose; CLI validation logic grows more conditional.
   - Effort: Medium

2. **Split Oracle and PostgreSQL connection descriptors** — introduce vendor-specific config objects and a connection factory/session abstraction.
   - Pros: cleaner long-term separation, easier to add vendor-specific validation and metadata behavior.
   - Cons: more refactoring, bigger compatibility/migration effort, likely exceeds this exploration’s first change slice.
   - Effort: High

### Recommendation

Use **Approach 1** for the initial PostgreSQL support change. The current code already centralizes connection/profile handling, so the safest path is to keep one persisted connection record, add an explicit database type, and store PostgreSQL schemas as part of that record. For PostgreSQL, validate the URL shape, then connect temporarily to enumerate schemas and let the user choose one or more before saving; default to `public` when it is available and no stronger choice is implied. At runtime, pass the selected schemas into the PostgreSQL session (preferably via `currentSchema`) so unqualified object names resolve correctly.

### Risks

- Existing SQL builders are Oracle-specific, so simply adding PostgreSQL connections will not make metadata commands portable.
- The shaded JAR may need `ServicesResourceTransformer` so both JDBC drivers’ `META-INF/services/java.sql.Driver` entries survive packaging.
- Legacy plain-text profile files need a compatibility story for missing type/schema fields.
- PostgreSQL schema selection is session behavior, not just stored metadata; connection creation must support that explicitly.

### Ready for Proposal

Yes — but the proposal should first confirm whether PostgreSQL support includes only connection setup/schema selection, or also PostgreSQL-aware metadata commands and SQL generation.
