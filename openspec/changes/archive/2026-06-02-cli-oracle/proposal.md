# Proposal: Oracle CLI/TUI for QA Oracle Workflows

## Intent

Turn `oracle-script-cli` into a lightweight terminal workspace for QA staff with server-only access: save/reuse Oracle connections, persist editor state and SQL history, and execute only the current statement at the cursor.

## Scope

### In Scope

- Persist registered database connections.
- Persist SQL written in the query editor (history/saved editor state).
- Execute the statement delimited by the final semicolon/current boundary, not the full editor buffer.
- Protect sensitive connection values, especially passwords, in local storage.
- Keep the UX simple for terminal-only QA workflows.

### Out of Scope

- Root JHipster application changes.
- New Oracle automation beyond the current command set.
- Rich GUI features that add complexity without clear QA value.

## Capabilities

### New Capabilities

- `connection-persistence`: register Oracle connections and store them locally with protected secrets.
- `editor-state-persistence`: save query history/editor state for later reuse.
- `statement-boundary-execution`: execute only the current SQL statement using semicolon-aware cursor context.

### Modified Capabilities

- `oracle-script-cli-core`: the current CLI/TUI flow must remain lightweight while adding persistence and safer SQL execution semantics.

## Approach

Extend the existing CLI/TUI with a minimal persistence layer and a cursor-aware SQL splitter. Reuse current JDBC and result rendering logic; store connection metadata in a local file with encrypted/protected secrets; persist editor history/state separately from execution output.

## Affected Areas

| Area                                                                            | Impact   | Description                                                           |
| ------------------------------------------------------------------------------- | -------- | --------------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` | Modified | Wire persistence, editor state, and statement-aware execution.        |
| `oracle-script-cli/src/main/java/com/example/oraclescript/SqlScriptRunner.java` | Modified | Execute only the current SQL statement from cursor context.           |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConfigStore.java`     | Modified | Persist connections with protected secret handling.                   |
| `oracle-script-cli/README.md`                                                   | Modified | Document connection storage, editor persistence, and execution rules. |

## Risks

| Risk                                                | Likelihood | Mitigation                                                                  |
| --------------------------------------------------- | ---------- | --------------------------------------------------------------------------- |
| Secret protection adds portability or UX friction   | Medium     | Keep storage local and lightweight; avoid heavy external dependencies.      |
| Semicolon boundary detection misses edge cases      | Medium     | Constrain scope to current statement semantics and test known SQL patterns. |
| Persistence format changes can break existing users | Medium     | Version the file format and keep a migration/rollback path.                 |

## Rollback Plan

Revert to the previous configuration format and execution behavior, preserving reusable helpers so stored connections and editor state can be ignored safely.

## Dependencies

- A terminal UI library choice and Oracle JDBC connectivity.
- A local encryption/protection approach for stored secrets.

## Success Criteria

- [ ] A user can save and reload Oracle connections with protected passwords.
- [ ] Query editor content is persisted and restored for QA follow-up work.
- [ ] Executing from the cursor runs only the current semicolon-delimited statement.
