# Proposal: Fullscreen DB TUI UX

## Intent

The current GUI2 DB manager still feels constrained in real terminals. Make it consume the full terminal, resize cleanly, and behave like a Neovim-style workspace while preserving existing query, metadata, and connection services.

## Scope

### In Scope

- Full-screen responsive layout: left explorer, right SQL editor, bottom results/logs, header/footer.
- Robust focus/shortcut handling for WezTerm: Tab/Shift+Tab, F1/F2/F3/F5, plus optional Ctrl shortcuts.
- Wizard-style Oracle/PostgreSQL connection creation and metadata actions (`tables`, `describe`, `indexes`) from both editor and left menu.

### Out of Scope

- Autocomplete, theme support, multiple tabs, and deeper SQL intelligence.
- Changes to provider/query semantics or persistence beyond the UI flow.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `interactive-cli-workspace`: enforce true full-terminal GUI2 layout, resize behavior, focus shortcuts, and header/footer status.
- `interactive-connection-creation`: upgrade the connection flow to a wizard/form for Oracle and PostgreSQL.

## Approach

Keep GUI2 as the shell and move layout/focus ownership into the workspace root. Reuse existing session, metadata, and connection services; change widget composition, resize handling, and shortcut routing only. Preserve script-friendly non-interactive commands.

## Affected Areas

| Area                                                                  | Impact   | Description                                                                     |
| --------------------------------------------------------------------- | -------- | ------------------------------------------------------------------------------- |
| `openspec/specs/interactive-cli-workspace/spec.md`                    | Modified | Tighten full-screen, resize, focus, footer/header, and metadata-entry behavior. |
| `openspec/specs/interactive-connection-creation/spec.md`              | Modified | Define the wizard/form flow and provider-specific validation/defaults.          |
| `oracle-script-cli/src/main/java/com/example/oraclescript/*`          | Modified | Workspace layout, event routing, connection dialog, and status rendering.       |
| `oracle-script-cli/src/test/java/com/example/oraclescript/*Test.java` | Modified | Add coverage for shortcuts, resizing, and wizard flow.                          |

## Risks

| Risk                                       | Likelihood | Mitigation                                                         |
| ------------------------------------------ | ---------- | ------------------------------------------------------------------ |
| Shortcut handling differs across terminals | Medium     | Prefer Lanterna-safe mappings and validate in WezTerm smoke tests. |
| Layout regressions on resize               | Medium     | Add resize-focused tests and keep a compact fallback path.         |

## Rollback Plan

Revert the GUI2 layout/shortcut changes and restore the previous workspace wiring. Keep session, provider, and persistence code untouched so one-shot commands and metadata routing remain stable.

## Dependencies

- Lanterna GUI2 widgets available in the current runtime.
- Existing connection, metadata, and SQL execution services remain unchanged.

## Success Criteria

- [ ] Workspace fills the terminal and resizes with it instead of appearing as a small corner window.
- [ ] Connection creation works as a wizard for Oracle and PostgreSQL.
- [ ] Metadata actions run from both the left menu and the SQL editor with reliable keyboard focus.
