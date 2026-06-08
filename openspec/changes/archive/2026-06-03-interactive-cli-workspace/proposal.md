# Proposal: Interactive CLI Workspace

## Intent

Make `java -jar target/oracle-script-cli.jar` open an interactive terminal workspace by default so terminal-only QA can inspect connections, edit SQL, and run statements without remembering flags. Keep the CLI script-friendly for automation.

## Scope

### In Scope

- No-args launch opens the interactive workspace.
- `workspace` becomes an interactive alias.
- Preserve one-shot execution behind an explicit command.
- Provide a line-oriented REPL with ASCII dashboard, help, exit, connection switching/creation, PostgreSQL schema selection, buffer editing, and execution.

### Out of Scope

- Full curses/TUI dependency.
- Mouse support or graphical UI.
- Remote collaboration or session sync.

## Capabilities

### New Capabilities

- `interactive-cli-workspace`: interactive startup flow, dashboard, REPL commands, and terminal navigation.

### Modified Capabilities

- `oracle-script-cli-core`: default entrypoint, help/usage behavior, and command routing around interactive vs one-shot modes.

## Approach

Use a Java 8 line-oriented REPL with ASCII redraws, reusing existing connection persistence, editor-state persistence, SQL execution, safety checks, and result rendering. Keep non-interactive commands intact for scripts and route the interactive mode through the current dispatcher rather than adding a heavy TUI library.

## Affected Areas

| Area                                                                                                                             | Impact   | Description                                                    |
| -------------------------------------------------------------------------------------------------------------------------------- | -------- | -------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java`                                                  | Modified | default launch mode and interactive bootstrapping              |
| `oracle-script-cli/src/main/java/com/example/oraclescript/CommandDispatcher.java`                                                | Modified | interactive alias and explicit one-shot command routing        |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionRegistry.java` / `ConfigStore.java`                          | Reused   | list/switch/create saved Oracle and PostgreSQL connections     |
| `oracle-script-cli/src/main/java/com/example/oraclescript/EditorStateStore.java`                                                 | Reused   | workspace buffer/history persistence                           |
| `oracle-script-cli/src/main/java/com/example/oraclescript/SqlScriptRunner.java` / `SqlConsoleRenderer.java` / `SafetyGuard.java` | Reused   | execution, result rendering, and destructive-action safeguards |
| `oracle-script-cli/README.md`                                                                                                    | Modified | document the default interactive UX                            |
| `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java`                                                            | Modified | no-args launch and workspace flow coverage                     |

## Risks

| Risk                                                       | Likelihood | Mitigation                                         |
| ---------------------------------------------------------- | ---------- | -------------------------------------------------- |
| Users confuse workspace mode with the old one-shot command | Med        | keep explicit command naming and help text         |
| Interactive behavior is harder to test                     | Med        | add process-level smoke tests plus seam/unit tests |
| Basic line editing feels limited                           | Med        | keep controls simple and clearly documented        |

## Rollback Plan

Restore the current usage-printing default in `main()`, keep the explicit one-shot command path, and remove the interactive entrypoint wiring/tests.

## Dependencies

- Existing connection, editor, and execution seams remain available.

## Success Criteria

- [ ] No-args launch opens the interactive workspace.
- [ ] `workspace` opens the same interactive workspace.
- [ ] Explicit one-shot execution remains available for scripts.
- [ ] Users can list/switch connections, create Oracle/PostgreSQL connections, choose PostgreSQL schemas, edit/run SQL, access help, and exit from the terminal.
