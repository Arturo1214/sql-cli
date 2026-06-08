# Design: Interactive CLI Workspace

## Technical Approach

Add a dependency-free Java 8 interactive layer around the existing CLI services. `OracleScriptCli.run()` will route no arguments and `workspace` to a line-oriented REPL, while the current cursor-aware one-shot behavior moves to an explicit `run-current` command so scripts keep a stable path. The REPL owns only terminal flow and delegates persistence, metadata, execution, rendering, safety, and statement selection to existing classes.

## Architecture Decisions

| Decision        | Choice                                                                                                                                                                      | Alternatives considered                                 | Rationale                                                                                |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------- | ---------------------------------------------------------------------------------------- |
| Interactive UI  | Java 8 `BufferedReader`/`PrintStream` REPL with ASCII dashboard                                                                                                             | Curses-style TUI, external terminal library             | Fits Maven Java 8 module, SSH QA workflow, no new dependency, easier unit/process tests. |
| Command routing | `OracleScriptCli`: no args and `workspace` start REPL; `run-current` keeps old workspace semantics                                                                          | Make `workspace` both interactive and one-shot by flags | Avoids ambiguous behavior and preserves automation through an explicit command.          |
| State ownership | New REPL session state object, persisted through `EditorStateStore`                                                                                                         | Store state inside `OracleScriptCli` static methods     | Keeps the entrypoint thin and lets tests inject files/streams.                           |
| Backend reuse   | Call `ConnectionRegistry`, `ConfigStore`, `ProtectedSecretStore`, `MetadataProviderFactory`, `SqlScriptRunner`, `SqlStatementSelector`, `SqlConsoleRenderer`, `SafetyGuard` | Duplicate SQL/metadata logic in REPL                    | Keeps behavior consistent with existing specs and avoids new database-specific branches. |

## Data Flow

```text
OracleScriptCli ──no args/workspace──> InteractiveWorkspace
InteractiveWorkspace ──renders──> WorkspaceDashboardRenderer
        │
        ├─ connections/use/new ──> ConnectionRegistry/ConfigStore/ProtectedSecretStore
        ├─ schemas/metadata ────> MetadataProviderFactory ──> SqlScriptRunner
        ├─ editor/run ──────────> EditorStateStore + SqlStatementSelector + SafetyGuard + SqlScriptRunner
        └─ results/errors ──────> SqlConsoleRenderer
```

## File Changes

| File                                                                                       | Action        | Description                                                                                                                                                 |
| ------------------------------------------------------------------------------------------ | ------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java`            | Modify        | Route no-args and `workspace` to REPL; rename old workspace executor to `run-current`; expose package-private seams for tests where needed.                 |
| `oracle-script-cli/src/main/java/com/example/oraclescript/CommandDispatcher.java`          | Modify        | Add `run-current`; keep `workspace`, `help`, metadata, history, and script commands recognized.                                                             |
| `oracle-script-cli/src/main/java/com/example/oraclescript/InteractiveWorkspace.java`       | Create        | Own REPL loop, active connection, command dispatch, prompting, execution orchestration, and clean exit.                                                     |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceDashboardRenderer.java` | Create        | Render ASCII dashboard: active connection, schemas, buffer preview, history, last result/error, command hints.                                              |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceCommand.java`           | Create        | Parse REPL input into commands: `help`, `connections`, `use`, `new connection`, `schemas`, `editor`, `buffer`, `run`, metadata commands, `history`, `exit`. |
| `oracle-script-cli/README.md`                                                              | Modify        | Document default workspace launch, `workspace` alias, REPL commands, and `run-current` for scripts.                                                         |
| `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java`                      | Modify/Create | Add REPL parser/renderer/session tests and update smoke/dispatcher coverage.                                                                                |

## Interfaces / Contracts

REPL commands are line-oriented, case-insensitive for command names, and do not require a leading colon: `help`, `connections`, `use <name>`, `new connection`, `schemas [list|use a,b]`, `editor`, `buffer set|append|show|clear`, `run [--force --confirm-risk YES]`, `tables [filter]`, `desc <table>`, `sample <table> [limit]`, `history`, `exit|quit`.

`run` selects the current/last buffer statement with `SqlStatementSelector`, validates with `SafetyGuard`, executes via `SqlScriptRunner.executeSingle`, records SQL history through `EditorStateStore`, and prints with `SqlConsoleRenderer`.

## Testing Strategy

| Layer         | What to Test                                                               | Approach                                                                                                                                       |
| ------------- | -------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| Unit          | command parsing, dashboard output, state transitions                       | New `WorkspaceCommandTest`, `WorkspaceDashboardRendererTest`, `InteractiveWorkspaceTest` with in-memory streams/temp files.                    |
| Integration   | no-args startup, `workspace` alias, `run-current` compatibility, help text | Extend `OracleScriptCliSmokeTest` process tests; feed `help\nexit\n` through stdin.                                                            |
| Service reuse | connection listing/switching, destructive confirmation, metadata routing   | Reuse existing `ConnectionRegistryTest`, `SafetyGuardTest`, metadata tests; add REPL orchestration assertions with stub runner where possible. |
| E2E           | Not applicable                                                             | No external DB E2E in this module; keep smoke tests driver-free or use existing stubs.                                                         |

## Migration / Rollout

No data migration required. Existing profiles, registered connections, protected secrets, and editor state files remain in place. Rollout is command-level: document `run-current` as the script-friendly replacement for old `workspace` one-shot execution.

## Open Questions

- [ ] Should old `workspace --buffer ... --dry-run` remain as a temporary compatibility shim with a deprecation warning, or should it fail fast and point to `run-current`?
