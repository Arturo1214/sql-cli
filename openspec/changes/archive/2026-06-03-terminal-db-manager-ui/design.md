# Design: Terminal DB Manager UI

## Technical Approach

Keep `InteractiveWorkspace` as a line-oriented REPL and replace only the redraw surface with a deterministic, dependency-free ANSI layout. `WorkspaceDashboardRenderer` will render either a split-pane screen or a compact non-ANSI-safe layout from the existing session state plus connection summaries. This satisfies the interactive workspace delta while preserving `OracleScriptCli` one-shot commands and current SQL execution/metadata semantics.

## Architecture Decisions

| Option                                        | Tradeoff                                                                                  | Decision                                                                      |
| --------------------------------------------- | ----------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------- |
| Custom ANSI renderer vs Lanterna/JLine        | Custom renderer keeps Java 8 and dependency-light packaging; no raw-key editing.          | Use custom ANSI strings and keep `readLine()` commands.                       |
| Renderer owns layout vs workspace owns layout | Renderer-owned layout keeps command dispatch untouched and makes snapshots deterministic. | Add layout/model helpers under `WorkspaceDashboardRenderer`.                  |
| Runtime terminal probing vs env/default size  | Java 8 has no portable ioctl; env vars are testable and safe.                             | Read `COLUMNS`/`LINES`, fallback to 100x30, compact below minimum.            |
| ANSI always vs safe fallback                  | ANSI improves dashboard feel but breaks `TERM=dumb`/captured logs.                        | Disable ANSI when `TERM=dumb`, `NO_COLOR` is set, or tests request safe mode. |

## Data Flow

    stdin line ──→ WorkspaceCommand ──→ InteractiveWorkspace.Session
                                                │
                                                ├─ connection registry/editor store
                                                ├─ SQL executor → SqlConsoleRenderer table
                                                └─ DashboardState + connection summaries
                                                                    │
                         TerminalCapabilities + Layout ──→ WorkspaceDashboardRenderer
                                                                    │
                                         ANSI split screen or compact fallback

## File Changes

| File                                                                                           | Action               | Description                                                                                                                                         |
| ---------------------------------------------------------------------------------------------- | -------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceDashboardRenderer.java`     | Modify               | Render left connections/actions, main SQL buffer, bottom results, and status/help bar; include compact fallback and ANSI-safe mode.                 |
| `oracle-script-cli/src/main/java/com/example/oraclescript/InteractiveWorkspace.java`           | Modify               | Pass connection summaries into dashboard state, store last command output in state, and continue printing via redraw rather than changing dispatch. |
| `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java`                | No behavioral change | Keep no-args/workspace entrypoints and explicit command routing intact.                                                                             |
| `oracle-script-cli/src/test/java/com/example/oraclescript/WorkspaceDashboardRendererTest.java` | Modify               | Snapshot/assert split-pane labels, truncation, compact fallback, and non-ANSI output.                                                               |
| `oracle-script-cli/src/test/java/com/example/oraclescript/InteractiveWorkspaceTest.java`       | Modify               | Assert existing commands still work and redraw includes active connection, buffer, results, and status.                                             |
| `oracle-script-cli/src/test/java/com/example/oraclescript/OracleScriptCliSmokeTest.java`       | Modify               | Update no-args/workspace launch assertions to expect split-pane markers while one-shot commands remain unchanged.                                   |

## Interfaces / Contracts

`WorkspaceDashboardRenderer.DashboardState` expands to include `List<ConnectionSummary> connections` and `String statusMessage`. New package-private value helpers inside the renderer:

```java
static final class TerminalSize {

  int width;
  int height;
}

static final class TerminalCapabilities {

  boolean ansi;
  TerminalSize size;
}

```

Rendering contract: `render(state)` keeps current default behavior but internally resolves capabilities from environment/system properties; tests can call an overload `render(state, capabilities)` for deterministic output. Minimum split size: about `80x24`; below that, render compact readable sections without cursor-control ANSI.

## Testing Strategy

| Layer       | What to Test                                                               | Approach                                                                       |
| ----------- | -------------------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| Unit        | Pane layout, truncation, compact fallback, ANSI-safe mode                  | Renderer tests with fixed `TerminalCapabilities` and string snapshots/markers. |
| Integration | REPL command loop preserves use/new/buffer/run/history and redraw state    | Existing `InteractiveWorkspaceTest` with fake registry/executor.               |
| E2E         | No args and `workspace` launch split UI; explicit commands avoid workspace | Existing process smoke tests; no new dependencies in `pom.xml`.                |

## Migration / Rollout

No migration required. Roll out as a renderer/session-state change only; persisted connection profiles and editor history remain compatible.

## Open Questions

- [ ] None.
