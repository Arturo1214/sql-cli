# Proposal: TUI UX Flow Corrections

## Intent

Make the raw Lanterna workspace behave like a terminal DB manager: a real left connections/actions panel, right SQL editor, bottom results pane, and clear active-connection header/footer. Fix shortcut handling so the raw flow is navigable and executable without breaking script-friendly commands.

## Scope

### In Scope

- Split the raw workspace into explicit left/right/bottom regions with visible active connection context.
- Add keyboard navigation for connections/actions (`arrows`, `j/k`), `Enter` to select a connection and focus the editor, `Ctrl+R` to run the current SQL, and `Ctrl+H` for help.
- Add a form-like interactive connection creation flow for Oracle and PostgreSQL.
- Preserve existing one-shot/script commands and fallback behavior.

### Out of Scope

- New SQL parser or editor intelligence.
- Autocomplete/highlighting work beyond current rendering rules.
- Database migration or persistence model changes.

## Capabilities

### New Capabilities

- `interactive-connection-creation`: modal/form-driven Oracle/PostgreSQL connection creation with validation and save flow.

### Modified Capabilities

- `interactive-cli-workspace`: workspace layout, panel focus, navigation, execution shortcuts, and active connection display.
- `oracle-script-cli-core`: preserve help and non-interactive command paths while adding the new raw-TUI shortcuts.

## Approach

Refactor the raw workspace into an explicit focus/state model: connection panel, editor, and results panel. Route raw keys through the state machine so selection, execution, and help are deterministic. Keep the existing non-interactive command path intact and reuse existing connection validation/persistence rules in the new creation flow.

## Affected Areas

| Area                                                                                                                | Impact   | Description                                             |
| ------------------------------------------------------------------------------------------------------------------- | -------- | ------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/RawTerminalWorkspace.java`                                | Modified | Layout/rendering and raw input loop.                    |
| `oracle-script-cli/src/main/java/com/example/oraclescript/TuiEventRouter.java`                                      | Modified | Keybinding map for execute/help/navigation.             |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceScreenState.java` / `WorkspaceStateReducer.java` | Modified | Focus, selection, and connection-flow state.            |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceViewModel.java`                                  | Modified | Header/footer, active connection, and pane composition. |
| `oracle-script-cli/src/main/java/com/example/oraclescript/InteractiveWorkspace.java`                                | Modified | Interactive connection-creation flow.                   |
| `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java`                                               | Modified | Navigation, shortcut, and creation-flow coverage.       |

## Risks

| Risk                                              | Likelihood | Mitigation                                                                                   |
| ------------------------------------------------- | ---------- | -------------------------------------------------------------------------------------------- |
| `Ctrl+R` conflicts with the old refresh contract  | High       | Update help text and keep refresh behavior only where it is not the active execution action. |
| Interactive connection creation becomes too large | Medium     | Keep the form flow minimal and reuse existing validation/persistence code.                   |
| Layout regressions in the raw renderer            | Medium     | Add focused rendering and shortcut tests before widening the refactor.                       |

## Rollback Plan

Revert the raw workspace layout and keybinding changes, restoring the previous linear renderer and shortcut map while leaving persistence and script commands untouched.

## Dependencies

- Existing connection validation/persistence rules for Oracle and PostgreSQL.

## Success Criteria

- [ ] The workspace shows a true left panel, right editor, and bottom results area with active connection visible.
- [ ] `Ctrl+R`, `Ctrl+H`, arrows, `j/k`, and `Enter` behave as specified.
- [ ] Oracle/PostgreSQL connections can be created through the interactive form flow.
- [ ] Script commands still run non-interactively and the fallback path remains available.
