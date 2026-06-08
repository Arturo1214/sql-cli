# Delta for Interactive CLI Workspace

## MODIFIED Requirements

### Requirement: Open an interactive workspace

The system MUST open a Lanterna-backed full-terminal GUI2 workspace when the user starts the CLI without arguments or invokes the `workspace` command, and MUST keep explicit one-shot commands available without forcing the workspace.
(Previously: the interactive workspace was described as a split-pane shell; this change makes it own the full terminal and resize with it.)

#### Scenario: Start from no arguments

- GIVEN the user runs the packaged CLI with no arguments
- WHEN the application starts
- THEN the full-terminal workspace opens

#### Scenario: Run an explicit command

- GIVEN the user provides a one-shot command explicitly
- WHEN the command executes
- THEN it completes without entering the workspace

### Requirement: Manage database connections in the workspace

The system MUST render a left explorer, right SQL editor, bottom results/logs area, and visible footer/status; MUST expose saved connections and connection actions in the explorer; MUST allow Enter to activate the selected connection; and MUST allow `tables`, `describe`, and `indexes` actions from both the editor and the explorer menu.
(Previously: connections were listed in a side panel, but the full workspace layout and metadata entry points were not fully defined.)

#### Scenario: Switch connections from the explorer

- GIVEN multiple saved connections exist
- WHEN the user selects another connection in the left explorer and presses Enter
- THEN that connection becomes active
- AND subsequent workspace actions use it

#### Scenario: Run metadata from the editor or menu

- GIVEN a connection is active
- WHEN the user chooses `tables`, `describe`, or `indexes` from the editor or the left menu
- THEN the selected metadata command runs for the active connection

### Requirement: Edit and execute the current SQL buffer

The system MUST show the editable SQL buffer in the right pane, MUST render query output in the bottom results pane, MUST keep help and status visible, and MUST execute the current SQL with `Ctrl+R` while preserving script-friendly command paths.
(Previously: editing and execution were described for a narrower workspace; this change keeps the command path intact while anchoring the editor in the right pane.)

#### Scenario: Execute the current statement

- GIVEN the buffer contains SQL with multiple statements
- WHEN the user presses Ctrl+R
- THEN the current SQL is executed
- AND the result appears in the bottom pane

#### Scenario: Reject execution with an empty buffer

- GIVEN the buffer is empty
- WHEN the user presses Ctrl+R
- THEN the workspace reports that nothing is ready to execute

### Requirement: Navigate the workspace with keyboard shortcuts

The system MUST support WezTerm-safe keyboard navigation using Tab/Shift+Tab, F1/F2/F3/F5, and optional Ctrl shortcuts, and MUST route those keys to the same workspace actions across supported terminals.
(Previously: the raw workspace used a smaller shortcut set and did not define the terminal-safe function-key path.)

#### Scenario: Move focus with Tab navigation

- GIVEN the workspace is open
- WHEN the user presses Tab or Shift+Tab
- THEN focus moves between the explorer, editor, results, and footer areas

#### Scenario: Use function keys for common actions

- GIVEN the workspace is open in WezTerm
- WHEN the user presses F1, F2, F3, or F5
- THEN the mapped help, focus, metadata, or execute action runs

### Requirement: Handle small terminal sizes gracefully

The system MUST recompute the layout on terminal resize and MUST fall back to a compact readable layout when the terminal is too small to show the full workspace, without losing access to connections, editor content, or results.
(Previously: resize behavior was limited to a static split-pane fallback.)

#### Scenario: Resize into a wider terminal

- GIVEN the compact fallback is active
- WHEN the terminal becomes larger
- THEN the full layout is restored

#### Scenario: Render in a small terminal

- GIVEN the terminal height or width is below the minimum
- WHEN the workspace renders
- THEN the compact layout is shown
- AND the user can continue the current workflow
