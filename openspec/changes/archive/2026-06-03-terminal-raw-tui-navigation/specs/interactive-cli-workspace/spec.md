# Delta for Interactive CLI Workspace

## ADDED Requirements

### Requirement: Navigate the workspace with keyboard shortcuts

The system MUST provide keyboard-driven focus navigation in the raw terminal workspace.

#### Scenario: Move focus between panels

- GIVEN the workspace is open with multiple panels visible
- WHEN the user presses Ctrl+Left, Ctrl+J, Ctrl+Right, or Ctrl+L
- THEN focus moves between the connection/actions, editor, results, and help/status areas

#### Scenario: Refresh the focused view

- GIVEN the user is viewing a populated panel
- WHEN the user presses Ctrl+R
- THEN the focused view refreshes without losing the active connection or editor content

### Requirement: Prepare the SQL editor for future enhancements

The system MUST isolate editor state and cursor behavior behind an abstraction that can later support syntax highlighting, autocomplete, and correction, while keeping those features deferred.

#### Scenario: Keep the editor plain for now

- GIVEN the user is editing SQL in the workspace
- WHEN the editor renders
- THEN it remains functional as plain text input
- AND advanced assistance is not exposed yet

## MODIFIED Requirements

### Requirement: Open an interactive workspace

The system MUST open a Lanterna-backed full-screen interactive workspace when the user starts the CLI without arguments or invokes the `workspace` command, and MUST keep explicit one-shot commands available without forcing the workspace.
(Previously: an ANSI split-pane workspace was opened, but the raw terminal TUI now becomes the primary interactive mode.)

#### Scenario: Start from no arguments

- GIVEN the user runs the packaged CLI with no arguments
- WHEN the application starts
- THEN the full-screen workspace opens

#### Scenario: Open from workspace command

- GIVEN the user enters the `workspace` command
- WHEN the command is executed
- THEN the same interactive workspace opens

#### Scenario: Run an explicit command

- GIVEN the user provides a one-shot command explicitly
- WHEN the command executes
- THEN it completes without entering the workspace

### Requirement: Manage database connections in the workspace

The system MUST expose saved connections and connection actions in a left-side panel, including selecting the active connection, creating new Oracle or PostgreSQL connections, and routing metadata actions from the active connection.
(Previously: the workspace showed a split-pane connection list and only described saved connections and creation at a high level.)

#### Scenario: Switch connections from the side panel

- GIVEN multiple saved connections exist
- WHEN the user selects another connection in the side panel
- THEN subsequent workspace actions use the selected connection

#### Scenario: Create a PostgreSQL connection with default schema

- GIVEN the user creates a new PostgreSQL connection without choosing a schema
- WHEN the connection is saved
- THEN `public` is stored as the schema when available

#### Scenario: Ignore schema for Oracle

- GIVEN the user creates an Oracle connection with schema values
- WHEN the connection is saved
- THEN the schema selection is not applied to the Oracle profile

### Requirement: Edit and execute the current SQL buffer

The system MUST show the editable SQL buffer in the main pane, preserve entered commands and history across redraws, execute only the current statement, render query output in a bottom results pane, and keep help/status visible in the workspace.
(Previously: the workspace was described as a split-pane editor/results view without raw keybinding requirements.)

#### Scenario: Execute the current statement

- GIVEN the buffer contains SQL with multiple statements
- WHEN the user executes the active statement with double Enter
- THEN only the current statement is sent to the database
- AND the result appears in the bottom pane

#### Scenario: Preserve the buffer across redraws

- GIVEN the user has typed SQL and the screen redraws
- WHEN the workspace refreshes
- THEN the entered buffer remains intact
- AND prior commands remain available

#### Scenario: Reject execution with an empty buffer

- GIVEN the buffer is empty
- WHEN the user runs the current query
- THEN the workspace reports that nothing is ready to execute

#### Scenario: Ask for help and exit

- GIVEN the user is inside the workspace
- WHEN the user requests help with Ctrl+H or exits
- THEN the workspace shows usage guidance or terminates cleanly

### Requirement: Handle small terminal sizes gracefully

The system MUST detect when the terminal is too small to render the full workspace and MUST fall back to a compact readable layout without losing access to connections, editor content, or results.
(Previously: the fallback was described as a split-pane resize behavior under an ANSI-only layout.)

#### Scenario: Small terminal fallback

- GIVEN the terminal height or width is below the workspace minimum
- WHEN the workspace renders
- THEN the UI switches to the compact fallback layout
- AND the user can still continue the current workflow

#### Scenario: Resize back to a larger terminal

- GIVEN the compact fallback is active
- WHEN the terminal becomes large enough
- THEN the full-screen workspace is restored

## REMOVED Requirements

### Requirement: Remain dependency-light

(Reason: the workspace now depends on Lanterna to provide the raw full-screen terminal UI.)
