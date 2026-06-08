# Tasks: Terminal DB Manager UI

## Review Workload Forecast

| Field                   | Value                                                                             |
| ----------------------- | --------------------------------------------------------------------------------- |
| Estimated changed lines | 550-750                                                                           |
| 400-line budget risk    | High                                                                              |
| Chained PRs recommended | Yes                                                                               |
| Suggested split         | PR 1 renderer model/tests → PR 2 workspace wiring/tests → PR 3 smoke/docs/package |
| Delivery strategy       | ask-on-risk                                                                       |
| Chain strategy          | stacked-to-main                                                                   |

Decision needed before apply: Yes
Chained PRs recommended: Yes
Chain strategy: stacked-to-main
400-line budget risk: High

### Suggested Work Units

| Unit | Goal                                                | Likely PR | Notes                                                              |
| ---- | --------------------------------------------------- | --------- | ------------------------------------------------------------------ |
| 1    | Renderer layout model, ANSI panes, compact fallback | PR 1      | Base pending chain choice; renderer unit tests included.           |
| 2    | InteractiveWorkspace state/redraw integration       | PR 2      | Depends on PR 1; integration tests included.                       |
| 3    | CLI smoke, docs, package dependency guard           | PR 3      | Depends on PR 2; verifies entrypoints and no heavy TUI dependency. |

## Phase 1: Renderer TDD Foundation

- [x] 1.1 RED: Add `oracle-script-cli/src/test/java/com/example/oraclescript/WorkspaceDashboardRendererTest.java` cases for split-pane labels, active connection, SQL buffer, results, and status/help markers.
- [x] 1.2 GREEN: Modify `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceDashboardRenderer.java` `DashboardState` with `connections` and `statusMessage` fields.
- [x] 1.3 GREEN: Add package-private `TerminalSize` and `TerminalCapabilities` helpers plus deterministic `render(state, capabilities)` overload in `WorkspaceDashboardRenderer.java`.
- [x] 1.4 REFACTOR: Keep existing `render(state)` resolving `COLUMNS`, `LINES`, `TERM`, `NO_COLOR`, and default `100x30` without changing public callers.

## Phase 2: ANSI Layout and Compact Fallback

- [x] 2.1 RED: Add renderer tests for `80x24` split sizing, truncation, `TERM=dumb`/safe output, and below-minimum compact fallback.
- [x] 2.2 GREEN: Implement left connections/actions pane, main SQL editor pane, bottom results pane, and status/help bar in `WorkspaceDashboardRenderer.java`.
- [x] 2.3 GREEN: Implement compact readable sections in `WorkspaceDashboardRenderer.java` without cursor-control ANSI while preserving connections, editor content, and results.
- [x] 2.4 REFACTOR: Reuse `oracle-script-cli/src/main/java/com/example/oraclescript/SqlConsoleRenderer.java` output inside the results pane without modifying SQL rendering semantics.

## Phase 3: Workspace Integration

- [x] 3.1 RED: Update `oracle-script-cli/src/test/java/com/example/oraclescript/InteractiveWorkspaceTest.java` for active connection, buffer preservation, result pane output, and status after redraw.
- [x] 3.2 GREEN: Modify `oracle-script-cli/src/main/java/com/example/oraclescript/InteractiveWorkspace.java` to pass connection summaries, buffer, last output, and status into `DashboardState`.
- [x] 3.3 GREEN: Preserve existing `use`, `new`, `buffer`, `run`, and `history` command dispatch in `InteractiveWorkspace.java` while only changing redraw state.
- [x] 3.4 REFACTOR: Keep PostgreSQL schema defaults and active-connection behavior unchanged by avoiding provider/registry changes.

## Phase 4: Smoke, Docs, and Package Verification

- [x] 4.1 RED: Update `oracle-script-cli/src/test/java/com/example/oraclescript/OracleScriptCliSmokeTest.java` for no-args/workspace split markers and explicit one-shot commands avoiding workspace.
- [x] 4.2 GREEN: Ensure `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` routing remains behaviorally unchanged.
- [x] 4.3 RED/GREEN: Add a package guard test/assertion that `oracle-script-cli/pom.xml` does not add Lanterna, JLine, curses, or heavy TUI runtime dependencies.
- [x] 4.4 REFACTOR: Update `oracle-script-cli/README.md` or existing CLI docs with split-pane workspace notes and compact fallback behavior.

## Phase 5: Verification

- [x] 5.1 Run `mvn -pl oracle-script-cli test` from repository root and fix only failures tied to this change.
- [x] 5.2 Run/package `oracle-script-cli` smoke path to verify no-args workspace, `workspace`, and one-shot commands match the spec scenarios.
