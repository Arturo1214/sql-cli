# Tasks: Nvim-Style DB TUI

## Review Workload Forecast

| Field                   | Value                                                                                 |
| ----------------------- | ------------------------------------------------------------------------------------- |
| Estimated changed lines | 700-950                                                                               |
| 400-line budget risk    | High                                                                                  |
| Chained PRs recommended | Yes                                                                                   |
| Suggested split         | PR 1 GUI2 foundation → PR 2 controller/dialog/session → PR 3 raw removal, smoke, docs |
| Delivery strategy       | ask-on-risk with user-approved continuation                                           |
| Chain strategy          | stacked-to-main                                                                       |

Decision needed before apply: No
Chained PRs recommended: Yes
Chain strategy: stacked-to-main
400-line budget risk: High

### Suggested Work Units

| Unit | Goal                                             | Likely PR | Notes                                         |
| ---- | ------------------------------------------------ | --------- | --------------------------------------------- |
| 1    | GUI2 shell/layout behind launcher seam           | PR 1      | Base main; RED layout/launcher tests first.   |
| 2    | Controller, connection dialog, session callbacks | PR 2      | Base PR 1; RED controller/dialog tests first. |
| 3    | Remove raw active shell, smoke/package/docs      | PR 3      | Base PR 2; preserve scripts/fallback.         |

## Phase 1: RED Foundation Tests

- [x] 1.1 Create `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2WorkspaceLayoutTest.java` asserting left explorer, SQL editor, bottom results/logs, status/help widgets exist.
- [x] 1.2 Update `oracle-script-cli/src/test/java/com/example/oraclescript/WorkspaceLauncherTest.java` to expect GUI2 for supported terminals and fallback for unsupported terminals.
- [x] 1.3 Add RED assertions that raw stacked line composition is not used by the active workspace launcher.

## Phase 2: GREEN GUI2 Shell and Layout

- [x] 2.1 Create `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2TerminalWorkspace.java` with `Screen`, `MultiWindowTextGUI`, `BasicWindow`, and clean shutdown.
- [x] 2.2 Create `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2WorkspaceLayout.java` building explorer, multiline SQL `TextBox`, results/logs, status, and help rows.
- [x] 2.3 Modify `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` and `WorkspaceLauncher.java` to wire GUI2 while keeping script commands unchanged.

## Phase 3: RED Controller/Dialog Tests

- [x] 3.1 Create `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2WorkspaceControllerTest.java` for selection, metadata actions, Enter behavior by context, Ctrl+R execution, Ctrl+H help, and Esc close.
- [x] 3.2 Create `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2ConnectionDialogTest.java` for validation, cancel, Oracle schema ignore, and PostgreSQL `public` default.

## Phase 4: GREEN Controller/Dialog Integration

- [x] 4.1 Create `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2WorkspaceController.java` mapping `ActionListBox` callbacks to `InteractiveWorkspace.Session`.
- [x] 4.2 Create `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2ConnectionDialog.java` and call `session.createConnectionFromAction(...)` only after valid input.
- [x] 4.3 Refresh results/status widgets after connection selection, metadata actions, connection creation, and `session.runCurrentBuffer(text, offset)`.

## Phase 5: Raw Deprecation, Smoke, Docs, Package

- [x] 5.1 Delete or deprecate active use of `RawTerminalWorkspace.java`, `WorkspaceViewModel.java`, `*Component.java`, `WorkspaceScreenState.java`, `WorkspaceStateReducer.java`, and `TuiEventRouter.java` raw drawing paths.
- [x] 5.2 Update affected raw tests to GUI2 contracts; keep reusable SQL intelligence tests unchanged and out of this scope.
- [x] 5.3 Update `oracle-script-cli/src/test/java/com/example/oraclescript/OracleScriptCliSmokeTest.java`, `OracleScriptCliDocumentationTest.java`, and `oracle-script-cli/README.md` for GUI2 workspace behavior.
- [x] 5.4 Run module-local `mvn test` and `mvn package` from `oracle-script-cli`; smoke `target/oracle-script-cli.jar` startup/help without database access.
