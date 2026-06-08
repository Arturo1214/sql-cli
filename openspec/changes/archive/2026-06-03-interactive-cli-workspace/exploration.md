## Exploration: interactive-cli-workspace

### Current State

`java -jar target/oracle-script-cli.jar` with no arguments still prints usage and exits. Help is a static command list, and command parsing is flat in `OracleScriptCli.main()`. The module already has most backend seams needed for an interactive workspace: persistent connection storage, protected secrets, editor-state persistence, cursor-aware statement selection, metadata routing for Oracle/PostgreSQL, safe execution guards, and readable terminal result rendering.

The missing piece is the interactive loop itself: there is no REPL, no screen redraw, no active-connection switching flow, and no in-terminal command/help navigator. The existing `workspace` command is currently a one-shot statement executor, not a terminal workspace.

### Affected Areas

- `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` — no-args entrypoint, command dispatch, help/usage behavior, and current `workspace` semantics.
- `oracle-script-cli/src/main/java/com/example/oraclescript/CommandDispatcher.java` — command registry will need an interactive entrypoint or alias.
- `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionRegistry.java` / `ConfigStore.java` — already support saved connections/profiles that the workspace can list and switch between.
- `oracle-script-cli/src/main/java/com/example/oraclescript/EditorStateStore.java` — already persists buffer/history and is a strong fit for a workspace session state.
- `oracle-script-cli/src/main/java/com/example/oraclescript/SqlScriptRunner.java` / `SqlConsoleRenderer.java` / `SafetyGuard.java` — existing execution, rendering, and destructive-sql safety seams the workspace can reuse.
- `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java` — needs coverage for no-args launch, interactive command flow, connection switching, and help/navigation.
- `oracle-script-cli/README.md` — must document the new default UX and terminal workflow.

### Approaches

1. **Line-oriented REPL with ASCII dashboard** — Default no-args to a simple interactive loop that redraws a text dashboard showing connections, active profile, editor buffer, history, and last results; commands like `:connections`, `:use`, `:new`, `:help`, `:run`, `:quit` drive behavior.

   - Pros: Smallest viable change, Java 8 friendly, no new UI dependency, easiest to QA over SSH/terminal, and reuses existing persistence/execution code.
   - Cons: Not a true curses UI; limited keyboard ergonomics and no rich pane management.
   - Effort: Low/Medium

2. **Full curses-like TUI** — Build a multi-pane terminal interface with cursor navigation, separate result and editor panes, and richer key handling.

   - Pros: Best matches the requested “workspace” feel and can mimic the previously shown ASCII screen more closely.
   - Cons: Highest complexity, likely needs a terminal library or substantial custom input handling, and is hard to keep within the review budget.
   - Effort: High

3. **Hybrid command menu** — Start with a menu-first screen plus a REPL underneath: show numbered actions, redraw the workspace after each command, and allow power-user commands for direct execution.
   - Pros: More discoverable than a bare REPL, still dependency-free, and can gradually grow into a richer TUI later.
   - Cons: More code than a plain REPL and still not a real full-screen TUI.
   - Effort: Medium

### Recommendation

Use **Line-oriented REPL with ASCII dashboard** as the smallest viable implementation. It satisfies the user’s no-args launch requirement, keeps the tool terminal-only and QA-friendly, avoids Java 8 dependency risk, and can be built from the existing persistence/execution primitives without disturbing the current one-shot command flow.

### Risks

- The current `workspace` command name already means “single-statement execution”; reusing it for interactive mode may confuse users unless the CLI clearly distinguishes `workspace` vs default launch.
- Without a terminal library, rich cursor-key editing/history navigation will be limited; the first version should treat line editing as basic and explicit.
- Interactive loops are harder to test than one-shot commands, so this will need process-level smoke tests plus seam-level unit tests.
- If the screen redraw is too minimal, the UX may feel like a command list with a prompt instead of a real workspace.

### Ready for Proposal

Yes. The next step is to define the interactive shell contract: startup screen, connection switching flow, editor commands, execution behavior, and whether `workspace` stays the one-shot statement command or becomes the default interactive entrypoint.
