# Tasks: Interactive CLI Workspace

## Review Workload Forecast

| Field                   | Value                                                           |
| ----------------------- | --------------------------------------------------------------- |
| Estimated changed lines | 650-900                                                         |
| 400-line budget risk    | High                                                            |
| Chained PRs recommended | Yes                                                             |
| Suggested split         | PR 1 tests/contracts → PR 2 REPL core → PR 3 routing/docs/smoke |
| Delivery strategy       | ask-on-risk                                                     |
| Chain strategy          | stacked-to-main                                                 |

Decision needed before apply: Yes
Chained PRs recommended: Yes
Chain strategy: stacked-to-main
400-line budget risk: High

### Suggested Work Units

| Unit | Goal                                                | Likely PR | Notes                                       |
| ---- | --------------------------------------------------- | --------- | ------------------------------------------- |
| 1    | RED contracts for parser, dashboard, routing, smoke | PR 1      | Base main; fails until implementation.      |
| 2    | REPL parser, dashboard, session orchestration       | PR 2      | Depends on PR 1; no CLI default switch yet. |
| 3    | Entrypoint routing, README, package smoke           | PR 3      | Depends on PR 2; completes rollout.         |

## Phase 1: RED Tests / Contracts

- [x] 1.1 Add `oracle-script-cli/src/test/java/com/example/oraclescript/WorkspaceCommandTest.java` for help, exit, connections, use, new connection, schemas, buffer, run, metadata commands.
- [x] 1.2 Add `WorkspaceDashboardRendererTest.java` asserting ASCII dashboard sections: active connection, schemas, buffer preview, history, last result/error, command hints.
- [x] 1.3 Add `InteractiveWorkspaceTest.java` for connection list/switch/create, PostgreSQL `public` default, Oracle schema ignore, empty-buffer run, help, and clean exit.
- [x] 1.4 Extend `CommandDispatcherTest.java` and `OracleScriptCliSmokeTest.java` for no-args workspace, `workspace` alias, `run-current`, preserved script commands, and `help\nexit\n` stdin.

## Phase 2: GREEN REPL Core

- [x] 2.1 Create `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceCommand.java` with Java 8 case-insensitive parsing for all REPL commands.
- [x] 2.2 Create `WorkspaceDashboardRenderer.java` to render deterministic ASCII output matching dashboard tests.
- [x] 2.3 Create `InteractiveWorkspace.java` with `BufferedReader`/`PrintStream` loop, active connection state, prompts, help, exit, and dashboard redraws.
- [x] 2.4 Wire `InteractiveWorkspace.java` to `ConnectionRegistry`, `ConfigStore`, `ProtectedSecretStore`, and PostgreSQL schema selection without duplicating persistence logic.
- [x] 2.5 Wire buffer/run flow through `EditorStateStore`, `SqlStatementSelector`, `SafetyGuard`, `SqlScriptRunner.executeSingle`, and `SqlConsoleRenderer`.

## Phase 3: GREEN Entrypoint / Compatibility

- [x] 3.1 Modify `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` so no args and `workspace` open `InteractiveWorkspace`.
- [x] 3.2 Move old one-shot workspace behavior to explicit `run-current` in `OracleScriptCli.java` without entering the REPL.
- [x] 3.3 Modify `CommandDispatcher.java` so `workspace`, `run-current`, `help`, metadata, history, and existing script commands remain discoverable.

## Phase 4: REFACTOR / Verification / Docs

- [x] 4.1 Refactor package-private seams only where tests require stream/file injection; keep Java 8 and no new UI dependencies.
- [x] 4.2 Run `cd oracle-script-cli && mvn test` and `mvn package`; verify smoke tests use the shaded jar.
- [x] 4.3 Update `oracle-script-cli/README.md` with default launch, `workspace`, REPL commands, connection flow, buffer/run, help/exit, and `run-current` for automation.
