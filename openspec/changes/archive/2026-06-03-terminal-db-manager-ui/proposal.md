# Proposal: Terminal DB Manager UI

## Intent

Upgrade the current line-oriented workspace into a lightweight ANSI split-pane terminal DB manager feel, without introducing a heavy TUI dependency yet. The goal is to improve SQL inspection and context switching while preserving existing REPL commands and script-friendly one-shot commands.

## Scope

### In Scope

- Add a dependency-free ANSI split-pane dashboard renderer.
- Present connections, SQL buffer, and execution/results/help in separate terminal regions.
- Preserve current REPL commands, help text, and non-interactive script commands.

### Out of Scope

- Heavy TUI frameworks (Lanterna, curses-style libraries, etc.).
- True raw-key cursor editing or full mouse/focus navigation.
- Database execution semantics or provider routing changes.

## Capabilities

### New Capabilities

- None

### Modified Capabilities

- `interactive-cli-workspace`: workspace presentation changes from a line-oriented dashboard to an ANSI split-pane layout.
- `oracle-script-cli-core`: CLI entrypoints and scripted commands MUST remain intact while the interactive path changes.

## Approach

Keep the existing workspace loop and command dispatch. Introduce a terminal layout model plus an ANSI renderer that redraws the screen in zones (connections/actions, editor, results/help). Reuse current connection registry, editor state, and SQL result rendering, but adapt them to fit a split-pane screen.

## Affected Areas

| Area                                                                                       | Impact   | Description                                                      |
| ------------------------------------------------------------------------------------------ | -------- | ---------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/InteractiveWorkspace.java`       | Modified | Keeps REPL behavior, wires the new screen model and redraw flow. |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceDashboardRenderer.java` | Modified | Renders ANSI split panes instead of a single-column dashboard.   |
| `oracle-script-cli/src/main/java/com/example/oraclescript/SqlConsoleRenderer.java`         | Modified | Reused inside the results pane.                                  |
| `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java`                      | Modified | Update rendering/CLI contract tests for the new layout.          |

## Risks

| Risk                                           | Likelihood | Mitigation                                                      |
| ---------------------------------------------- | ---------- | --------------------------------------------------------------- |
| Layout breaks on small terminals               | Medium     | Clamp pane widths/heights and degrade gracefully.               |
| Tests become brittle due to redraw output      | Medium     | Isolate rendering into deterministic string snapshots.          |
| UI feels “fake split-pane” without key editing | Medium     | Make the first slice explicit about preserving line input only. |

## Rollback Plan

Revert the renderer/layout changes and restore the current single-column dashboard while keeping the same command handlers and CLI entrypoints.

## Dependencies

- None beyond the existing Java 8 module and terminal ANSI support.

## Success Criteria

- [ ] The workspace opens with a visible ANSI split-pane layout.
- [ ] Existing REPL and script commands still work without behavior regressions.
- [ ] No heavy TUI dependency is introduced in this slice.
