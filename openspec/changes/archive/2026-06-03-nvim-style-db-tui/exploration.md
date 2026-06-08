## Exploration: nvim-style-db-tui

### Current State

The current raw workspace is still visually and behaviorally stacked. `RawTerminalWorkspace` reads terminal keys, but `WorkspaceViewModel.compose()` collapses the left panel, editor, results, and help into line lists, and `LanternaScreenDriver.draw()` prints those lists sequentially from row 0 instead of placing real panes. The result is a full-screen text dump with focus labels, not a true split-layout TUI. Editor interaction is also manual: `BasicSqlEditorComponent` is plain string state, cursor handling is limited, and focus is simulated in state/router logic rather than by a real input widget.

### Affected Areas

- `oracle-script-cli/src/main/java/com/example/oraclescript/RawTerminalWorkspace.java` — owns the Lanterna screen loop and currently paints the stacked output.
- `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceViewModel.java` — composes the current pseudo-layout as flat line arrays.
- `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionListComponent.java` — renders connections/actions as text rows, not a navigable explorer widget.
- `oracle-script-cli/src/main/java/com/example/oraclescript/BasicSqlEditorComponent.java` — plain text buffer with limited manual cursor/edit behavior.
- `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceScreenState.java` / `WorkspaceStateReducer.java` / `TuiEventRouter.java` — focus and navigation are simulated in app state, not delegated to widgets.
- `oracle-script-cli/src/main/java/com/example/oraclescript/HelpStatusComponent.java` — help/status is text-only and tied to the current stacked renderer.
- `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` / `WorkspaceLauncher.java` — raw workspace bootstrap decides whether this UI or the fallback REPL runs.
- `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java` — current tests assert stacked rendering and raw key routing, so they will need a new widget/layout contract.

### Approaches

1. **Keep custom raw screen drawing** — rebuild the current Lanterna `Screen` renderer into real coordinates/panels by hand while preserving the state reducer and manual key loop.

   - Pros: smallest dependency change, reuses most existing session logic, keeps tests close to current architecture.
   - Cons: still hand-rolled focus/cursor management, harder to make the editor feel native, likely to stay brittle on resize/navigation.
   - Effort: Medium/High

2. **Move the workspace shell to Lanterna GUI2** — use `MultiWindowTextGUI` plus `SplitPanel`, `Panel`, `ActionListBox`, `TextBox`, and a bottom read-only results area.
   - Pros: true split-pane layout, built-in focus handling, much closer to a terminal database manager, easiest path to a real navigable editor.
   - Cons: larger refactor of rendering/input wiring, tests must shift from flat text snapshots to widget behavior, some custom state logic will become redundant.
   - Effort: Medium

### Recommendation

Move the workspace shell to **Lanterna GUI2**, but keep the existing session/business logic intact. That is the smallest credible path to the requested UX: left explorer/menu, right multiline SQL editor, bottom results/logs, and a connection-creation dialog. Reuse the current `Session`/persistence/safety seams; only replace the presentation and focus model.

### Risks

- The current editor model will need an adapter so `TextBox` cursor behavior and current-statement execution still match existing safety/persistence rules.
- GUI2 focus and resize behavior can differ from the current raw loop, so navigation tests will need to be rewritten instead of patched.
- If we keep any custom rendering in the shell, we may accidentally recreate the same stacked-feel problem.

### Ready for Proposal

Yes — propose a GUI2-backed workspace shell and explicitly defer advanced editor intelligence (syntax highlighting/completion) until the split layout and focus model are stable.
