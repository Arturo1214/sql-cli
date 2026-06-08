# Design: Terminal Raw TUI Navigation

## Technical Approach

Replace the current line-oriented `InteractiveWorkspace.run()` loop with a Lanterna full-screen shell while keeping `OracleScriptCli` routing and all one-shot commands unchanged. The existing `InteractiveWorkspace.Session` remains the application state/service facade for connection selection, metadata SQL, safety checks, editor persistence, and SQL execution. New TUI classes translate keyboard events into state mutations, then render Lanterna panels for connections/actions, SQL editing, results, and status/help. `WorkspaceCommand` remains only for the legacy/text command path during transition.

## Architecture Decisions

| Option                                                               | Tradeoff                                                                                                     | Decision                                                                     |
| -------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------- |
| Lanterna 3.x (`com.googlecode.lanterna:lanterna`, Java 8 compatible) | Adds a runtime dependency but provides raw key events, resize handling, and full-screen widgets.             | Add Lanterna to `pom.xml`; verify shaded JAR startup and Java 8 compilation. |
| Reuse `InteractiveWorkspace.Session`                                 | Some methods need narrower APIs for cursor-aware execution, but avoids duplicating registry/execution logic. | Keep Session as the app model and add TUI-facing methods where needed.       |
| Pure reducer for key routing                                         | Slightly more code up front.                                                                                 | Introduce testable focus/event reducers independent from Lanterna I/O.       |
| Editor abstraction now, advanced editor later                        | No syntax highlighting/autocomplete in this slice.                                                           | Create plain text editor component with extension hooks.                     |

## Data Flow

    OracleScriptCli ── no args/workspace ──→ TerminalWorkspaceShell
        │                                      │
        └── explicit commands stay current     ├── KeyMapper → WorkspaceReducer
                                               ├── Components render Session state
                                               └── Session → Registry/Metadata/Runner/Safety/Renderer

Double Enter in the editor asks the editor model for `buffer + cursorOffset`, selects the current statement via `SqlStatementSelector`, runs `SafetyGuard`, executes through `WorkspaceSqlExecutor`, and writes `SqlExecutionResult.consoleTable()` to the results panel.

## File Changes

| File                                                                         | Action        | Description                                                                                          |
| ---------------------------------------------------------------------------- | ------------- | ---------------------------------------------------------------------------------------------------- |
| `oracle-script-cli/pom.xml`                                                  | Modify        | Add Lanterna dependency; keep compiler source/target 1.8 and shade plugin.                           |
| `src/main/java/com/example/oraclescript/InteractiveWorkspace.java`           | Modify        | Delegate interactive mode to the new Lanterna shell; preserve existing Session behavior.             |
| `src/main/java/com/example/oraclescript/tui/TerminalWorkspaceShell.java`     | Create        | Own terminal creation, screen lifecycle, resize loop, clean shutdown.                                |
| `src/main/java/com/example/oraclescript/tui/WorkspaceScreenState.java`       | Create        | Focus, selected connection index, help visibility, compact/full layout mode.                         |
| `src/main/java/com/example/oraclescript/tui/WorkspaceKeyMapper.java`         | Create        | Convert Lanterna `KeyStroke` into domain actions: focus, refresh, execute, help, exit, editor input. |
| `src/main/java/com/example/oraclescript/tui/WorkspaceReducer.java`           | Create        | Apply actions to screen/session state without terminal side effects.                                 |
| `src/main/java/com/example/oraclescript/tui/SqlEditorComponent.java`         | Create        | Plain SQL buffer/cursor abstraction; extension points for highlighting/autocomplete/correction.      |
| `src/main/java/com/example/oraclescript/tui/ConnectionPanel.java`            | Create        | Render saved connections/actions and selection.                                                      |
| `src/main/java/com/example/oraclescript/tui/ResultsPanel.java`               | Create        | Render last result/error using existing table strings.                                               |
| `src/main/java/com/example/oraclescript/tui/StatusHelpBar.java`              | Create        | Render shortcuts, status, and help overlay.                                                          |
| `src/test/java/com/example/oraclescript/tui/*Test.java`                      | Create        | Unit tests for key mapping, reducer, focus, editor model.                                            |
| `src/test/java/com/example/oraclescript/OracleScriptCliSmokeTest.java`       | Modify        | Replace dependency-light assertion; smoke no-args/workspace without brittle ANSI snapshot checks.    |
| `src/test/java/com/example/oraclescript/WorkspaceDashboardRendererTest.java` | Modify/Delete | Retire static ANSI renderer tests as rendering moves to components.                                  |

## Interfaces / Contracts

```java
interface SqlEditorComponent {
  String buffer();
  int cursorOffset();
  void handleText(String text);
  void handleNavigation(EditorAction action);
  List<EditorDecoration> decorations(); // empty until highlighting/autocomplete/correction
}

```

Shortcuts: `Ctrl+Left/Ctrl+J/Ctrl+Right/Ctrl+L` move focus across connections, editor, results, status/help; `Ctrl+R` refreshes focused view; double Enter executes current statement; `Ctrl+H` toggles help; Escape/Ctrl+C exits cleanly.

## Testing Strategy

| Layer   | What to Test                                                                         | Approach                                                                           |
| ------- | ------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------- |
| Unit    | Key mapping, focus order, refresh, double Enter detection, editor cursor/buffer      | JUnit 4 tests with pure reducer/model classes.                                     |
| Unit    | Session integration with active connection, safety, metadata, results                | Extend existing `InteractiveWorkspaceTest` with fake executor/registry.            |
| Smoke   | No-args and `workspace` route enter/exit TUI; one-shot commands stay non-interactive | Process tests with controlled stdin; avoid asserting exact terminal escape output. |
| Package | Lanterna shaded JAR starts on Java 8 target                                          | Maven package smoke in verification.                                               |

## Migration / Rollout

No data migration required. Roll out as a replacement for interactive workspace only; preserve `run-current`, `exec`, metadata commands, config, connection files, and editor history format.

## Risks

- Terminal behavior varies by `TERM`, SSH, CI, and resize events; keep terminal I/O isolated.
- Lanterna screen tests can be brittle; most behavior must stay in pure unit-tested reducers.
- Existing tests assert ANSI strings and must move to behavior-level assertions.

## Open Questions

- [ ] Confirm final Lanterna 3.x version during implementation with Maven/Java 8 build.
