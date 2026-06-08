# Proposal: Nvim-Style DB TUI

## Intent

Replace the current stacked/raw-screen workspace with a Lanterna GUI2 shell that feels like nvim: explorer left, SQL editor right, results/logs bottom, plus visible status/help. Keep session, persistence, safety, metadata, query services, and script commands intact.

## Scope

### In Scope

- GUI2-backed workspace shell with real split panes and focus management.
- Left explorer/menu for saved connections and actions.
- Connection creation dialog, multiline SQL editor, bottom results/logs, status/help.

### Out of Scope

- Syntax highlighting, autocomplete, and parser/correction improvements.
- Changes to session/persistence/query semantics beyond UI wiring.

## Capabilities

### New Capabilities

- `gui2-workspace-shell`: Lanterna GUI2 split-pane workspace with editor, explorer, results/logs, and dialog flow.

### Modified Capabilities

- `interactive-cli-workspace`: replace raw stacked rendering with GUI2 widgets and nvim-style layout/focus behavior.

## Approach

Introduce a GUI2 workspace root that owns panes, dialogs, and focus traversal. Reuse existing connection/session/query services through adapters instead of rewriting business logic. Keep execution commands, persistence, and safety checks wired through the same service boundaries while moving rendering and input handling into GUI2 widgets.

## Affected Areas

| Area                                                                                 | Impact           | Description                                                           |
| ------------------------------------------------------------------------------------ | ---------------- | --------------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/RawTerminalWorkspace.java` | Removed/Modified | Replace the custom raw screen loop with GUI2 workspace bootstrapping. |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceViewModel.java`   | Modified         | Reframe layout state for panes, focus, and dialog visibility.         |
| `oracle-script-cli/src/main/java/com/example/oraclescript/*Component.java`           | Modified         | Adapt explorer/editor/results/help to widget-backed rendering.        |
| `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java`      | Modified         | Preserve workspace/script entrypoints with new shell wiring.          |
| `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java`                | Modified         | Shift assertions from stacked text output to GUI2 behavior.           |

## Risks

| Risk                                | Likelihood | Mitigation                                                             |
| ----------------------------------- | ---------- | ---------------------------------------------------------------------- |
| GUI2 focus/navigation regressions   | Medium     | Keep navigation tests focused on pane switching and editor activation. |
| Hidden coupling to the raw renderer | Medium     | Preserve service boundaries and replace rendering in one layer only.   |

## Rollback Plan

Restore the raw workspace entrypoint and stacked renderer, keep service-layer changes untouched, and revert GUI2 shell wiring/tests if focus or layout proves unstable.

## Dependencies

- Lanterna GUI2 widgets available in the current runtime.
- Existing session, persistence, metadata, and query services remain stable.

## Success Criteria

- [ ] Workspace opens as a true split-pane GUI2 shell with left explorer, right editor, and bottom results/logs.
- [ ] Connection creation and script commands still work without changing service semantics.
- [ ] Layout/focus behavior is stable enough to defer editor intelligence work.
