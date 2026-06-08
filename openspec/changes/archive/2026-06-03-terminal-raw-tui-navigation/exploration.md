# Exploration: terminal-raw-tui-navigation

## status

ready_for_proposal

## executive_summary

The current workspace is still a line-oriented REPL: `InteractiveWorkspace.run()` reads stdin line by line, `WorkspaceCommand.parse()` tokenizes commands, and `WorkspaceDashboardRenderer` only paints a static ANSI dashboard from session state. Lanterna is a feasible fit for the requested raw TUI because it provides full-screen terminal panels and keyboard events, while the repository already uses Maven Shade for packaging. JLine remains the wrong abstraction here because its strength is line editing/history/completion, not full-screen database-manager layouts.

## artifacts

- `oracle-script-cli/pom.xml` — already shaded; needs Lanterna dependency validation.
- `oracle-script-cli/src/main/java/com/example/oraclescript/InteractiveWorkspace.java` — current line-based session loop and command dispatch.
- `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceDashboardRenderer.java` — current ANSI snapshot renderer; likely superseded by a Lanterna screen layer.
- `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceCommand.java` — current text command parser; useful for command fallback, not raw key navigation.
- `oracle-script-cli/src/main/java/com/example/oraclescript/SqlStatementSelector.java` — current current-statement selection logic; editor caret handling will evolve from this.
- `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` — entrypoint/workspace bootstrap.
- `oracle-script-cli/src/main/java/com/example/oraclescript/SqlConsoleRenderer.java` — results rendering helper for bottom panel output.
- `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java` — existing coverage for renderer, session loop, parser, and smoke behavior.
- `openspec/specs/interactive-cli-workspace/spec.md` — current source spec still says dependency-light ANSI split-pane; it will need a Lanterna-aligned delta.

## next_recommended

Write the proposal/spec delta for a Lanterna-backed raw TUI and keep the first implementation slice tiny: focus switching, connection list navigation, SQL editor input, execute/help shortcuts, and bottom results panel. Defer syntax coloring, autocomplete, and query correction until the editor abstraction is stable.

## risks

- Exact Lanterna release compatibility with Java 8 still needs a version-level check before implementation.
- SSH/TERM/resize behavior can get brittle if the input loop and screen refresh model are not isolated early.
- Adding a real TUI will likely require updating tests that currently assert static ANSI snapshots and REPL text output.

## skill_resolution

Lanterna is the primary choice for the new full-screen terminal UI; JLine is only a counterexample and is not a fit for the panel-oriented UX. The prior dependency-light ANSI-only design is now superseded by this raw TUI direction.
