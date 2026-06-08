# Delta for Interactive CLI Workspace

## MODIFIED Requirements

### Requirement: Manage database connections in the workspace

The system MUST expose saved connections and connection actions in a left-side panel, MUST show the active connection context in the header or footer, MUST allow selecting the active connection with Enter, and MUST keep create-connection actions available for Oracle and PostgreSQL.
(Previously: connections were listed in a side panel, but the active context and selection flow were not fully defined.)

#### Scenario: Select a connection from the left panel

- GIVEN multiple saved connections exist
- WHEN the user moves to a connection and presses Enter
- THEN that connection becomes active
- AND subsequent workspace actions use it

#### Scenario: Show active connection context

- GIVEN a connection is active
- WHEN the workspace renders
- THEN the header or footer shows the active connection context
- AND the connection type remains visible

#### Scenario: Create a database connection

- GIVEN the user chooses to create a new Oracle or PostgreSQL connection
- WHEN the creation flow completes successfully
- THEN the connection is available for later selection

### Requirement: Edit and execute the current SQL buffer

The system MUST show the editable SQL buffer in the right-side main pane, MUST render query output in a bottom results pane, MUST keep help and status visible, and MUST execute the current SQL with Ctrl+R while preserving script-friendly command paths.
(Previously: the buffer was rendered in the main pane, execution was tied to current-statement behavior, and help/exit handling was less explicit.)

#### Scenario: Execute the current SQL with Ctrl+R

- GIVEN the buffer contains SQL
- WHEN the user presses Ctrl+R
- THEN the current SQL is executed
- AND the results appear in the bottom pane

#### Scenario: Reject execution with an empty buffer

- GIVEN the buffer is empty
- WHEN the user presses Ctrl+R
- THEN the workspace reports that nothing is ready to execute

#### Scenario: Preserve the buffer across redraws

- GIVEN the user has typed SQL
- WHEN the workspace redraws
- THEN the entered buffer remains intact

### Requirement: Navigate the workspace with keyboard shortcuts

The system MUST support keyboard navigation in the raw workspace using arrows and j/k for the connection panel, MUST use Enter to activate the selected connection and move focus to the editor, and MUST expose Ctrl+H for help.
(Previously: focus navigation used a different shortcut set and did not define Enter-to-select.)

#### Scenario: Move selection in the connection panel

- GIVEN the connection panel is focused
- WHEN the user presses an arrow key or j/k
- THEN the selection moves between connections and actions

#### Scenario: Activate a connection and focus the editor

- GIVEN a connection is selected in the panel
- WHEN the user presses Enter
- THEN the connection becomes active
- AND focus moves to the editor

#### Scenario: Open help from the workspace

- GIVEN the workspace is open
- WHEN the user presses Ctrl+H
- THEN the help guidance is shown
