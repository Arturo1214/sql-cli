# Design: Fullscreen DB TUI UX

## Technical Approach

Keep the existing Lanterna GUI2 path, but make `Gui2TerminalWorkspace` and `Gui2WorkspaceLayout` own a true full-terminal shell instead of fixed preferred widgets. The workspace will use a full-screen `BasicWindow`, a root fill layout, dynamic size recomputation from `Screen.getTerminalSize()`/resize events, and the existing `InteractiveWorkspace.Session` for query execution, metadata, connection persistence, provider defaults, and safety. Autocomplete, themes, and tabs stay deferred.

## Architecture Decisions

| Decision                                                     | Alternatives considered                                  | Rationale                                                                                                                          |
| ------------------------------------------------------------ | -------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| Use `Window.Hint.FULL_SCREEN` plus fill layout data          | Only increase `TextBox`/`ActionListBox` preferred sizes  | Preferred sizes caused the small corner-window effect; the window manager must be told to consume the full terminal.               |
| Recompute component sizes on terminal resize                 | Rely only on GUI2 implicit layout                        | Explicit size policy lets tests cover compact/full restoration and prevents stale editor/results heights.                          |
| Keep `InteractiveWorkspace.Session` as the business boundary | Move metadata/query/wizard persistence into GUI classes  | Existing commands, provider defaults, safety checks, and one-shot behavior remain stable.                                          |
| Add GUI2 key handling in `Gui2WorkspaceController`           | Revive deprecated `TuiEventRouter`                       | GUI2 components need focus-aware widget actions; the raw router is deprecated and maps Tab to autocomplete, which is out of scope. |
| Build a real connection form dialog                          | Keep placeholder result text in `openConnectionDialog()` | The proposal requires a wizard/form flow with validation and cancel behavior, not a status-only stub.                              |

## Data Flow

```text
OracleScriptCli / workspace command
  -> WorkspaceLauncher
  -> Gui2TerminalWorkspace(Screen, MultiWindowTextGUI)
  -> full-screen BasicWindow
  -> Gui2WorkspaceController
       -> Gui2WorkspaceLayout widgets
       -> InteractiveWorkspace.Session
       -> ConnectionRegistry / EditorStateStore / SqlScriptRunner / MetadataProvider
```

Resize flow: runner detects `Screen.doResizeIfNecessary()` or receives a resized terminal size, calls controller/layout `resize(TerminalSize)`, and the layout reapplies left explorer width, editor height, results height, and compact fallback.

Metadata flow: left menu actions call `runMetadata("tables"|"desc"|"indexes")`. Editor metadata shortcuts parse the current editor line/buffer with `WorkspaceCommand.parse(...)`; supported metadata commands route to `session.metadataCommand(...)`, otherwise status explains the command is not metadata.

## File Changes

| File                                                                                        | Action | Description                                                                                                                                                      |
| ------------------------------------------------------------------------------------------- | ------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2TerminalWorkspace.java`       | Modify | Create `MultiWindowTextGUI`, install full-screen window hint, expose resize polling hook, and stop screen cleanly.                                               |
| `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2WorkspaceLayout.java`         | Modify | Replace fixed `TerminalSize(60,12)`/`(28,12)` with computed full/compact sizes; build header, left explorer, right SQL `TextBox`, bottom results, status/footer. |
| `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2WorkspaceController.java`     | Modify | Own focus cycling, F/Ctrl shortcuts, resize refresh, metadata parsing from editor, query execution, and dialog orchestration.                                    |
| `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2ConnectionDialog.java`        | Modify | Add GUI2 wizard/form fields for type, name, JDBC URL, user, password, schemas, validation feedback, Save/Cancel.                                                 |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceCommand.java`            | Modify | Reuse/extend metadata parsing aliases only if editor command parsing needs normalization.                                                                        |
| `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2WorkspaceLayoutTest.java`     | Modify | Assert full-screen hint, no small fixed preferred sizes, full/compact sizing, header/footer, panel structure.                                                    |
| `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2WorkspaceControllerTest.java` | Modify | Cover Tab/Shift+Tab, F1/F2/F3/F5, Ctrl alternatives, editor metadata commands, resize refresh.                                                                   |
| `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2ConnectionDialogTest.java`    | Modify | Cover wizard save/cancel, required fields, Oracle schema ignore, PostgreSQL `public` default.                                                                    |
| `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2TerminalWorkspaceTest.java`   | Modify | Cover full-screen runner setup and resize hook with fake `Screen`.                                                                                               |

## Interfaces / Contracts

```java
final class Gui2WorkspaceController {

  boolean handleKeyStroke(KeyStroke keyStroke);

  void resize(TerminalSize terminalSize);

  Gui2ConnectionDialog.Result submitConnection(Gui2ConnectionDialog.Request request);
}

```

Shortcut contract: Tab/Shift+Tab cycle explorer/editor/results; F1/Ctrl+H help; F2/Ctrl+M run metadata command from editor; F3/Ctrl+L focus explorer; F5/Ctrl+R execute current SQL; Esc closes modal/window.

## Testing Strategy

| Layer       | What to Test                                  | Approach                                                          |
| ----------- | --------------------------------------------- | ----------------------------------------------------------------- |
| Unit        | Layout sizing and full-screen hints           | JUnit 4 component assertions with synthetic terminal sizes.       |
| Unit        | Key routing, metadata parsing, resize refresh | Controller tests with in-memory `Session` and capturing executor. |
| Unit        | Connection wizard validation/defaults         | Dialog tests without real databases.                              |
| Integration | Launcher starts/stops GUI2 safely             | Existing fake `Screen` runner tests.                              |
| E2E         | WezTerm behavior                              | Manual smoke only; no terminal E2E harness exists.                |

## Migration / Rollout

Phase 1: make layout full-screen/resizable behind current GUI2 tests. Phase 2: add keybindings and metadata editor parsing. Phase 3: replace placeholder connection dialog with wizard form. Phase 4: run targeted Maven tests and manual WezTerm smoke. No data migration required.

## Open Questions

- [ ] None blocking; exact function-key behavior may need manual WezTerm confirmation.
