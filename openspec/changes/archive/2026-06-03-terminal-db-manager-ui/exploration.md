## Exploration: terminal-db-manager-ui

### Current State

`oracle-script-cli` already has the core seams needed for a terminal manager: connection registry/persistence, Oracle/PostgreSQL metadata routing, SQL execution, safety checks, editor-state persistence, and a workspace loop. The current interactive mode is still line-oriented: `InteractiveWorkspace` reads `readLine()`, parses whole-line commands, and redraws a simple dashboard after each command. Results are rendered as plain ASCII tables, but there is no split-screen layout, cursor-based editor, or key-driven navigation.

### Affected Areas

- `oracle-script-cli/src/main/java/com/example/oraclescript/InteractiveWorkspace.java` — owns the workspace loop, command dispatch, connection switching, buffer editing, result/error state, and screen refresh.
- `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceDashboardRenderer.java` — currently renders a single-column dashboard; this is the main UX surface to reshape.
- `oracle-script-cli/src/main/java/com/example/oraclescript/SqlConsoleRenderer.java` — already formats tabular results and can be reused in a bottom results pane.
- `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` — entrypoint routing still launches the workspace on no args and must preserve script-friendly commands.
- `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionRegistry.java` / `EditorStateStore.java` — provide the connection list and persisted editor buffer/history that a richer UI can surface.
- `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java` — existing tests cover the current REPL/dashboard contract and would need to be expanded for any richer redraw model.

### Approaches

1. **Dependency-free ANSI dashboard redraw** — keep the existing command loop, but render a three-zone screen using ANSI clear/home sequences: left connections/actions, main SQL editor, and bottom results/help.

   - Pros: no new dependency, Java 8-safe, SSH-friendly, low blast radius, easy to unit test as string rendering.
   - Cons: still line-oriented input; no true cursor movement or inline editing; requires careful terminal-width handling.
   - Effort: Medium

2. **JLine-powered input + custom layout** — use JLine for history/key handling and build the split layout with ANSI rendering.

   - Pros: better terminal input ergonomics, history, completion, and raw key support; still portable over SSH.
   - Cons: more moving parts, layout still custom, dependency adds integration risk on Java 8.
   - Effort: Medium/High

3. **Lanterna/Text-UI** — adopt a full text UI library for split panes, focus management, and keyboard navigation.

   - Pros: closest to a real database manager feel; native split panes and navigation patterns.
   - Cons: heaviest dependency and refactor; more terminal compatibility risk; highest test/maintenance cost.
   - Effort: High

4. **Keep REPL and polish the dashboard only** — improve copy and result formatting without changing interaction model.
   - Pros: smallest code change.
   - Cons: does not materially address the requested database-manager feel.
   - Effort: Low

### Recommendation

Start with **dependency-free ANSI dashboard redraw**. It is the smallest credible step that materially improves UX toward the requested split-pane database manager feel while preserving Java 8, SSH portability, and the current tested execution/safety seams. If the team later wants true key-driven editing, add JLine after the dashboard model is stable.

### Risks

- A pseudo-split layout can still feel too REPL-like if the input model remains line-based.
- ANSI rendering may need width/height guards to avoid broken layouts on small terminals.
- Introducing raw screen redraws can make tests more brittle unless rendering is isolated behind a deterministic model.

### Ready for Proposal

Yes — recommend a proposal for an ANSI-based split layout first, with explicit non-goals around full curses-style editing in the initial slice.
