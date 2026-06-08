# Design: Nvim-Style DB TUI

## Technical Approach

Replace the custom raw `Screen` renderer with a Lanterna GUI2 workspace runner. The new shell will build a `MultiWindowTextGUI` + `BasicWindow` root, using GUI2 widgets for layout and focus: left `ActionListBox` for connections/actions, right multiline `TextBox` for SQL, bottom results/log panel, and fixed status/help rows. `InteractiveWorkspace.Session` remains the business boundary for saved connections, current buffer execution, metadata actions, persistence, safety, and provider defaults. Syntax highlighting, autocomplete, and SQL correction remain deferred; the editor is plain text.

## Architecture Decisions

| Decision                                                           | Alternatives considered                        | Rationale                                                                                                                            |
| ------------------------------------------------------------------ | ---------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| Use GUI2 `MultiWindowTextGUI`/`BasicWindow` as the workspace shell | Continue `Screen` + manual coordinates         | GUI2 gives real split panes, focus traversal, modal dialogs, and native text input; manual drawing caused the stacked pseudo-layout. |
| Keep `InteractiveWorkspace.Session` as the service boundary        | Move execution/registry logic into GUI classes | Preserves command semantics, persistence, safety checks, metadata routing, and fallback REPL behavior.                               |
| Introduce GUI-specific controller/layout classes                   | Reuse `WorkspaceViewModel` flat render model   | The current view model is line-list oriented; GUI2 needs component callbacks, widget state, and dialog orchestration instead.        |
| Keep a fallback non-GUI workspace                                  | Force GUI2 for all launches                    | Existing terminal support fallback protects unsupported/dumb terminals and script-friendly command paths.                            |

## Data Flow

```text
OracleScriptCli.defaultWorkspaceRunner
  -> WorkspaceLauncher
     -> Gui2TerminalWorkspace.run()
        -> Gui2WorkspaceController builds/updates GUI2 widgets
           -> InteractiveWorkspace.Session
              -> ConnectionRegistry / EditorStateStore / SqlScriptRunner / MetadataProvider
```

Selection flow: `ActionListBox` item callback selects a connection, runs metadata, or opens a dialog. Execution flow: Ctrl+R reads `TextBox.getText()`, computes cursor offset, calls `session.runCurrentBuffer(text, offset)`, then refreshes results/status widgets.

## File Changes

| File                                                                                                                                                                                    | Action           | Description                                                                                                                           |
| --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------- | ------------------------------------------------------------------------------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2TerminalWorkspace.java`                                                                                                   | Create           | Workspace runner that starts `Screen`, creates `MultiWindowTextGUI`, opens the `BasicWindow`, and handles clean shutdown.             |
| `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2WorkspaceController.java`                                                                                                 | Create           | Owns widget callbacks, session integration, Ctrl+R/Ctrl+H/Esc shortcuts, results/status refresh, and connection/action list rebuilds. |
| `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2WorkspaceLayout.java`                                                                                                     | Create           | Builds header, left `ActionListBox`, SQL `TextBox`, results panel, status/help rows, plus compact fallback layout.                    |
| `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2ConnectionDialog.java`                                                                                                    | Create           | Modal dialog for Oracle/PostgreSQL creation with validation and `session.createConnectionFromAction(...)`.                            |
| `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java`                                                                                                         | Modify           | Wire supported terminals to `Gui2TerminalWorkspace`; keep `InteractiveWorkspace` fallback and one-shot commands unchanged.            |
| `oracle-script-cli/src/main/java/com/example/oraclescript/RawTerminalWorkspace.java`                                                                                                    | Delete/Deprecate | Remove custom draw loop after GUI2 tests cover shell behavior.                                                                        |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceViewModel.java`, `*Component.java`, `WorkspaceScreenState.java`, `WorkspaceStateReducer.java`, `TuiEventRouter.java` | Modify/Delete    | Retain only reusable labels/formatting if useful; remove raw line composition and simulated focus state from the active shell.        |
| `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2WorkspaceControllerTest.java`                                                                                             | Create           | Unit-test callbacks with fake session/executor and component state.                                                                   |
| `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2ConnectionDialogTest.java`                                                                                                | Create           | Test validation, cancel, Oracle schema ignore, PostgreSQL `public` default.                                                           |
| `oracle-script-cli/src/test/java/com/example/oraclescript/WorkspaceLauncherTest.java`                                                                                                   | Modify           | Assert launcher chooses GUI2 runner when terminal is supported and fallback when unsupported.                                         |

## Interfaces / Contracts

```java
final class Gui2TerminalWorkspace implements WorkspaceLauncher.WorkspaceRunner {
    Gui2TerminalWorkspace(InteractiveWorkspace.Session session);
    public int run() throws IOException;
}

interface WorkspaceUiActions {
    void selectConnection(int index);
    void runMetadata(String action);
    void runCurrentSql();
    void openConnectionDialog(DatabaseType type);
}
```

## Testing Strategy

| Layer       | What to Test                                                                 | Approach                                                                       |
| ----------- | ---------------------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| Unit        | Controller callbacks, status/results refresh, connection/action list mapping | JUnit 4 with in-memory `Session` and capturing executor.                       |
| Unit        | Dialog validation/defaults/cancel                                            | Instantiate dialog/controller collaborators without real database connections. |
| Integration | Launcher wiring and fallback preservation                                    | Existing `WorkspaceLauncherTest` adapted from raw runner to GUI2 runner.       |
| E2E         | Real terminal rendering                                                      | Not automated; verify manually because no E2E terminal harness exists.         |

## Migration / Rollout

Phase 1 creates GUI2 classes behind `WorkspaceLauncher` while raw tests still document current behavior. Phase 2 switches `OracleScriptCli.defaultWorkspaceRunner()` to GUI2 and rewrites tests from flat text assertions to widget/controller behavior. Phase 3 removes/deprecates `RawTerminalWorkspace`, `WorkspaceViewModel`, and raw focus/router code once equivalent GUI2 coverage passes. No data migration required.

## Open Questions

- [ ] Confirm whether to delete raw renderer classes immediately or keep them package-private until one release as a rollback seam.
