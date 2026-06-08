# Design: Oracle CLI/TUI for QA Oracle Workflows

## Technical Approach

Extend the existing Java 8 `oracle-script-cli` shaded JAR as a terminal-only workspace. Keep JDBC execution and table rendering in `SqlScriptRunner`, but extract command routing, connection storage, editor state, statement selection, and risk confirmation into small package-private classes under `com.example.oraclescript`. This avoids a GUI dependency and directly supports the connection-persistence, editor-state-persistence, statement-boundary-execution, and oracle-script-cli-core specs.

## Architecture Decisions

| Decision            | Choice                                                                                                                                                      | Alternatives considered              | Rationale                                                                                                                              |
| ------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------- |
| Terminal workflow   | Add a lightweight interactive `workspace` command plus preserve all existing one-shot commands                                                              | Full curses/TUI dependency           | QA users need server-only operation; no extra UI dependency keeps Java 8 packaging simple.                                             |
| Secret storage      | Store connection metadata in properties files and protect password with JCE AES using a local per-user key file with owner-only permissions where supported | Keep plaintext; OS keychain          | Plaintext violates specs; OS keychain adds platform coupling and dependencies. JCE is available in Java 8 and keeps the tool portable. |
| Statement execution | Add a pure `SqlStatementSelector` that returns the current statement from buffer + cursor offset, then pass one statement to `SqlScriptRunner`              | Reuse current full-buffer split only | Current `splitStatements` executes every statement; specs require current statement only.                                              |
| Safety              | Require password re-prompt for destructive interactive execution; for non-interactive `--force`, require typed `--confirm-risk YES` or fail                 | Keep `--force` alone                 | Existing `--force` is too easy to misuse for QA destructive actions.                                                                   |

## Data Flow

    OracleScriptCli
      ├─ ParsedArgs / CommandDispatcher ──→ existing commands/help
      ├─ WorkspaceSession ──→ EditorStateStore ──→ ~/.oracle-script-cli/editor.properties
      ├─ ConnectionRegistry ──→ ProtectedSecretStore ──→ ~/.oracle-script-cli/connections/*.properties
      └─ SqlStatementSelector ──→ SafetyGuard ──→ SqlScriptRunner ──→ terminal table / CSV

## File Changes

| File                                                                                 | Action | Description                                                                                                                  |
| ------------------------------------------------------------------------------------ | ------ | ---------------------------------------------------------------------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java`      | Modify | Keep entry point, parse new `workspace`, `connections`, `validate`, and confirmation flags; delegate command handling.       |
| `oracle-script-cli/src/main/java/com/example/oraclescript/CommandDispatcher.java`    | Create | Centralize command routing currently embedded in `OracleScriptCli`.                                                          |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionRegistry.java`   | Create | Manage named connections, validation, listing, loading, and migration from legacy config files.                              |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ProtectedSecretStore.java` | Create | Encrypt/decrypt passwords using Java 8 JCE and local key material; never print secrets.                                      |
| `oracle-script-cli/src/main/java/com/example/oraclescript/EditorStateStore.java`     | Create | Persist current buffer and bounded SQL history separately from execution output.                                             |
| `oracle-script-cli/src/main/java/com/example/oraclescript/SqlStatementSelector.java` | Create | Semicolon-aware cursor statement extraction, respecting single-quoted strings and trailing semicolons.                       |
| `oracle-script-cli/src/main/java/com/example/oraclescript/SafetyGuard.java`          | Create | Detect destructive SQL and enforce password re-prompt or typed risk confirmation.                                            |
| `oracle-script-cli/src/main/java/com/example/oraclescript/SqlScriptRunner.java`      | Modify | Expose reusable single-statement execution path while preserving script/export behavior.                                     |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConfigStore.java`          | Modify | Keep backward-compatible legacy config loading; delegate new profile storage to `ConnectionRegistry`.                        |
| `oracle-script-cli/pom.xml`                                                          | Modify | Add JUnit 4 or JUnit 5 Maven test dependency compatible with Java 8.                                                         |
| `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java`                | Create | Pure unit tests for parser, statement selection, config validation, history, and safety.                                     |
| `oracle-script-cli/README.md`                                                        | Modify | Document protected storage, validation, workspace/editor history, current-statement execution, and destructive confirmation. |

## Interfaces / Contracts

```java
final class SqlStatementSelector {

  static String currentStatement(String buffer, int cursorOffset);
}

final class ConnectionRegistry {

  void save(String name, ConnectionConfig config);

  ConnectionConfig load(String name);

  void validate(ConnectionConfig config);
}

```

## Testing Strategy

| Layer       | What to Test                                                                                                    | Approach                                                                         |
| ----------- | --------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------- |
| Unit        | Statement selection, destructive SQL detection, connection validation, secret round-trip, editor history bounds | Maven tests without Oracle.                                                      |
| Integration | JDBC execution remains compatible                                                                               | Optional/manual or future Oracle XE profile; not required for pure design scope. |
| E2E         | CLI command help/workspace smoke                                                                                | Process-level smoke tests after unit seams exist.                                |

## Migration / Rollout

On first load, detect legacy `~/.oracle-script-cli*.properties`; import metadata and rewrite passwords through `ProtectedSecretStore`. Keep old files untouched until successful save, then warn users to remove plaintext backups.

## Open Questions

- [ ] Confirm whether non-interactive destructive commands may proceed with typed confirmation, or must always require password re-entry.
