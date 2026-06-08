## Exploration: TUI UX flow corrections

### Current State

The raw Lanterna path is a flat, line-by-line renderer: `RawTerminalWorkspace` reads keys, routes them through `TuiEventRouter`, and `WorkspaceViewModel.compose()` emits stacked title/connection/editor/results/help lines instead of a real left-menu/right-editor layout. `Ctrl+R` is currently mapped to `REFRESH`, while SQL execution only happens on `EXECUTE_CURRENT_STATEMENT` (double Enter) via `session.runCurrentBuffer(editor.text(), editor.cursorOffset())`.

Connection selection is partially modeled (`selectedConnectionIndex`, `session.selectConnectionAt()`), but no raw-TUI key path updates the selection or activates a connection on Enter. Connection creation is only available as a one-shot command (`new connection ...`) in `InteractiveWorkspace.Session`; there is no interactive/modal form flow yet. The raw status bar only shows connection name, not database type/schema.

### Affected Areas

- `oracle-script-cli/src/main/java/com/example/oraclescript/RawTerminalWorkspace.java` — raw input loop, execution trigger, screen drawing.
- `oracle-script-cli/src/main/java/com/example/oraclescript/TuiEventRouter.java` — current shortcut map; `Ctrl+R` is refresh, not run.
- `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceScreenState.java` / `WorkspaceStateReducer.java` — focus, selection, refresh state, but no connection navigation actions.
- `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceViewModel.java` / `ConnectionListComponent.java` / `ResultsPanelComponent.java` / `HelpStatusComponent.java` — current panel composition and status text.
- `oracle-script-cli/src/main/java/com/example/oraclescript/InteractiveWorkspace.java` — has connection/session helpers, but connection creation is CLI-style, not form-like.
- `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java` — current tests cover shortcuts/rendering, but not raw menu navigation, Enter selection, or interactive connection creation.
- `openspec/specs/interactive-cli-workspace/spec.md` / `connection-persistence/spec.md` / `statement-boundary-execution/spec.md` / `editor-state-persistence/spec.md` — current product rules that this UX change must reconcile.

### Approaches

1. **Incremental raw-TUI flow fix** — keep the existing components, but add real connection-panel navigation (up/down or j/k), Enter-to-select, focus transfer to editor, and a clearer status/header model. Add a dedicated execution shortcut only if the product really wants one.

   - Pros: smallest code surface, reuses current state/components, easier to verify.
   - Cons: still somewhat ad hoc; interactive connection creation remains awkward without a modal/subflow.
   - Effort: Medium

2. **Dedicated workspace flow/state-machine slice** — introduce explicit panel focus modes and a modal connection-creation flow with prompts for type, URL, username, password, and schemas where relevant.
   - Pros: matches the requested UX more closely; makes navigation and creation flows explicit.
   - Cons: larger refactor across routing, state, rendering, and tests.
   - Effort: High

### Recommendation

Treat this as a dedicated TUI flow change, not a bugfix. The smallest coherent first slice is the incremental raw-TUI flow fix: make connection navigation/select-to-editor work, clarify active connection in header/footer, and then add the interactive creation modal as the next slice if it proves too large for one review unit.

### Risks

- `Ctrl+R` is currently documented as refresh in the raw help overlay; changing it to run would conflict with the existing keyboard contract.
- The current raw renderer is linear, so getting a real left-menu/right-editor feel will require layout changes, not just shortcut tweaks.
- Connection creation needs schema-aware prompts; PostgreSQL defaults (`public`) and Oracle schema-ignoring behavior must stay consistent with existing persistence rules.

### Ready for Proposal

Yes — the next step should be a proposal/spec slice for a TUI flow refactor with explicit navigation and connection-creation UX.
