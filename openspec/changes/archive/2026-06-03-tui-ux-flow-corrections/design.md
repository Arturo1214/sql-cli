# Design: TUI UX Flow Corrections

## Technical Approach

Refactor the existing raw Lanterna path, not the script REPL. `RawTerminalWorkspace` remains the event loop, but it will use explicit state actions for connection/action navigation, form mode, help overlay, and `Ctrl+R` execution. `WorkspaceViewModel` will produce a split layout model for full terminals and keep the current compact fallback for small terminals. `InteractiveWorkspace.Session` remains the boundary for connection selection, creation, persistence, SQL execution, history, and metadata routing.

## Architecture Decisions

| Decision                             | Choice                                                                                                    | Alternatives considered                              | Rationale                                                                                                         |
| ------------------------------------ | --------------------------------------------------------------------------------------------------------- | ---------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| Raw workspace owns UX flow           | Extend `WorkspaceScreenState`, `WorkspaceAction`, and `WorkspaceStateReducer` with selection/form actions | Put navigation directly in `RawTerminalWorkspace`    | Keeps key behavior testable without Lanterna screens and matches the current reducer pattern.                     |
| `Ctrl+R` runs SQL in raw TUI         | Route `Ctrl+R` to `EXECUTE_CURRENT_STATEMENT`; remove double-Enter as the primary run path                | Preserve `Ctrl+R` refresh                            | Proposal explicitly requires `Ctrl+R` execution; refresh semantics are lower value than predictable run behavior. |
| Connection form reuses session rules | Add a small form state and call `Session.createConnectionFromAction(...)` on submit                       | Duplicate registry/config validation in UI           | Preserves PostgreSQL `public` default, Oracle schema ignore, protected persistence, and script command behavior.  |
| Split layout is render-model first   | Add pane geometry/line groups to `RenderedWorkspace`; Lanterna driver draws regions                       | Hard-code coordinates in `LanternaScreenDriver` only | Tests can assert layout/focus without terminal integration; driver only paints the model.                         |

## Data Flow

    KeyStroke -> TuiEventRouter -> WorkspaceAction -> WorkspaceStateReducer
        |                                              |
        | execute/select/create                         v
        +---------------------> InteractiveWorkspace.Session
                                  |       |
                                  v       v
                            ConnectionRegistry / SqlScriptRunner
                                  |
                                  v
                         WorkspaceViewModel -> ScreenDriver

## File Changes

| File                                                                                    | Action | Description                                                                                                                                            |
| --------------------------------------------------------------------------------------- | ------ | ------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceAction.java`         | Modify | Add `MOVE_SELECTION`, `SELECT_CURRENT`, `START_CONNECTION_FORM`, `UPDATE_FORM_FIELD`, `SUBMIT_FORM`, and directional navigation actions.               |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceScreenState.java`    | Modify | Store left-panel selected row, active form state, form fields, validation message, and help overlay state.                                             |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceStateReducer.java`   | Modify | Clamp navigation across connections/actions; handle Enter selection and form transitions.                                                              |
| `oracle-script-cli/src/main/java/com/example/oraclescript/TuiEventRouter.java`          | Modify | Map `j/k` and arrows to navigation, `Enter` to select/submit/newline by focus, `Ctrl+R` to execute, `Ctrl+H` to help, Esc to close modal/exit.         |
| `oracle-script-cli/src/main/java/com/example/oraclescript/RawTerminalWorkspace.java`    | Modify | Execute `Ctrl+R`, call `session.selectConnectionAt`, launch connection forms, submit create actions, and draw split panes through the existing driver. |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceViewModel.java`      | Modify | Compose header, left connections/actions, right SQL editor, bottom results, footer, help overlay, and compact fallback.                                |
| `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionListComponent.java` | Modify | Render selectable saved connections plus actions (`Tables`, `Describe`, `Indexes`, `New Oracle`, `New PostgreSQL`).                                    |
| `oracle-script-cli/src/main/java/com/example/oraclescript/HelpStatusComponent.java`     | Modify | Update shortcuts and active connection database/schema header/footer text.                                                                             |
| `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java`                   | Modify | Add reducer/router/view/session/launcher coverage for navigation, execution, form flow, help, and fallback.                                            |

## Interfaces / Contracts

- Left panel selection indexes cover saved connections first, then action rows. `Enter` on a connection calls `Session.selectConnectionAt(index)` and focuses `EDITOR`.
- `Ctrl+R` executes `session.runCurrentBuffer(editor.text(), editor.cursorOffset())` and updates `ResultsPanelComponent`.
- Form fields: type, name, JDBC URL, username, password, schemas. PostgreSQL empty schemas persist `public` when available; Oracle ignores schema values.
- Script commands (`new connection ...`, `run`, metadata commands) remain in `InteractiveWorkspace.run()` and are not routed through raw form state.

## Testing Strategy

| Layer       | What to Test                                         | Approach                                                                                   |
| ----------- | ---------------------------------------------------- | ------------------------------------------------------------------------------------------ |
| Unit        | Key routing and reducer flow                         | Extend `TuiEventRouterTest` and `WorkspaceStateReducerTest`.                               |
| Unit        | Split layout/header/footer/help/form render model    | Extend `WorkspaceViewModelTest`, `ConnectionListComponentTest`, `HelpStatusComponentTest`. |
| Integration | Raw loop execution/select/form without real terminal | Extend `WorkspaceLauncherTest` fake `ScreenDriver` and `InteractiveWorkspaceTest`.         |
| Regression  | Script commands/fallback                             | Keep existing REPL, CLI smoke, and launcher tests green via `mvn test`.                    |

## Migration / Rollout

No migration required. Implement in review slices: (1) router/reducer navigation, (2) split render/header/footer/help, (3) `Ctrl+R` execution/results, (4) connection creation form, (5) fallback/script regression hardening.

## Open Questions

- [ ] None.
