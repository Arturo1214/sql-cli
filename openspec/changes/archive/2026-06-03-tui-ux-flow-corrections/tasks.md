# Tasks: TUI UX Flow Corrections

## Review Workload Forecast

| Field                   | Value                                                                         |
| ----------------------- | ----------------------------------------------------------------------------- |
| Estimated changed lines | 450-650                                                                       |
| 400-line budget risk    | High                                                                          |
| Chained PRs recommended | Yes                                                                           |
| Suggested split         | PR 1 router/reducer → PR 2 split rendering/status → PR 3 execution/form/smoke |
| Delivery strategy       | ask-on-risk with user-approved automatic continuation                         |
| Chain strategy          | stacked-to-main                                                               |

Decision needed before apply: No
Chained PRs recommended: Yes
Chain strategy: stacked-to-main
400-line budget risk: High

### Suggested Work Units

| Unit | Goal                                 | Likely PR | Notes                                                 |
| ---- | ------------------------------------ | --------- | ----------------------------------------------------- |
| 1    | Event routing and reducer state      | PR 1      | Base `main`; router/reducer tests included.           |
| 2    | Split layout, help, active status    | PR 2      | Base PR 1 branch; render/component tests included.    |
| 3    | Ctrl+R execution and connection form | PR 3      | Base PR 2 branch; integration/smoke/package included. |

## Phase 1: RED - Router and Reducer Contracts

- [x] 1.1 Add failing `TuiEventRouterTest` cases for Ctrl+R execute, Ctrl+H help, arrows/j/k navigation, Enter select/submit, and Esc modal handling.
- [x] 1.2 Add failing `WorkspaceStateReducerTest` cases for clamped left-panel selection, connection activation focus shift, help overlay, and form transitions.

## Phase 2: GREEN - Navigation State

- [x] 2.1 Update `WorkspaceAction.java` with navigation, selection, help, execution, and form actions.
- [x] 2.2 Update `WorkspaceScreenState.java` with selected row, help overlay, form mode, form fields, and validation message.
- [x] 2.3 Update `WorkspaceStateReducer.java` and `TuiEventRouter.java` to satisfy Phase 1 tests.

## Phase 3: RED/GREEN - Split Rendering and Status

- [x] 3.1 Add failing `WorkspaceViewModelTest`, `ConnectionListComponentTest`, and `HelpStatusComponentTest` cases for left panel, right editor, bottom results, active connection, actions, and compact fallback.
- [x] 3.2 Update `WorkspaceViewModel.java`, `ConnectionListComponent.java`, `HelpStatusComponent.java`, and `ResultsPanelComponent.java` to render the split-pane model and current shortcuts.

## Phase 4: RED/GREEN - Execution and Connection Creation

- [x] 4.1 Add failing `WorkspaceLauncherTest`/`InteractiveWorkspaceTest` cases for Enter selecting a connection, Ctrl+R running SQL/results, empty-buffer feedback, and buffer preservation.
- [x] 4.2 Add failing `InteractiveWorkspaceTest` cases for Oracle/PostgreSQL form submit, cancel, validation feedback, PostgreSQL `public` default, and Oracle schema ignore.
- [x] 4.3 Update `RawTerminalWorkspace.java` to call session selection, execution, help/form routing, and split-pane drawing.
- [x] 4.4 Update `InteractiveWorkspace.java` session APIs to create connections from form actions using existing registry/config rules.

## Phase 5: Regression, Package, Cleanup

- [x] 5.1 Extend `OracleScriptCliSmokeTest` and `OracleScriptCliDocumentationTest` for no-args workspace, script command preservation, and help discoverability.
- [x] 5.2 Run targeted tests, then `mvn test` and `mvn package` from `oracle-script-cli`; update tasks with completion evidence during apply.
