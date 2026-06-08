# Delta for Interactive CLI Workspace

## MODIFIED Requirements

### Requirement: Open an interactive workspace

The system MUST open an ANSI split-pane interactive workspace when the user starts the CLI without arguments or invokes `workspace`, and MUST keep explicit one-shot commands available without forcing the workspace.
(Previously: Opened a line-oriented workspace with a single ASCII dashboard.)

#### Scenario: Start from no arguments

- GIVEN the user runs the packaged CLI with no arguments
- WHEN the application starts
- THEN the interactive workspace opens
- AND the split-pane layout is shown

#### Scenario: Run an explicit command

- GIVEN the user provides a one-shot command explicitly
- WHEN the command executes
- THEN it completes without entering the workspace

### Requirement: Manage database connections in the workspace

The system MUST expose saved connections and connection actions in a left-side panel, including selecting the active connection and creating new Oracle or PostgreSQL connections. PostgreSQL connections MUST continue to support schema selection and MUST default to `public` when available and no schema is chosen.
(Previously: Connections were managed through the line-oriented dashboard.)

#### Scenario: Switch connections from the side panel

- GIVEN multiple saved connections exist
- WHEN the user selects another connection in the side panel
- THEN subsequent workspace actions use the selected connection

#### Scenario: Create a PostgreSQL connection with default schema

- GIVEN the user creates a new PostgreSQL connection without choosing a schema
- WHEN the connection is saved
- THEN `public` is stored as the schema when available

### Requirement: Edit and execute the current SQL buffer

The system MUST show the editable SQL buffer in the main pane, preserve entered commands and history across redraws, execute only the current statement, and render query output in a bottom results pane. Help and status information MUST remain visible in the workspace.
(Previously: Editing and execution were driven through line-oriented commands.)

#### Scenario: Execute the current statement

- GIVEN the buffer contains SQL with multiple statements
- WHEN the user executes the active statement
- THEN only the current statement is sent to the database
- AND the result appears in the bottom pane

#### Scenario: Preserve the buffer across redraws

- GIVEN the user has typed SQL and the screen redraws
- WHEN the workspace refreshes
- THEN the entered buffer remains intact
- AND prior commands remain available

## ADDED Requirements

### Requirement: Handle small terminal sizes gracefully

The system MUST detect when the terminal is too small to render the full split-pane layout and MUST fall back to a compact readable layout without losing access to connections, editor content, or results.

#### Scenario: Small terminal fallback

- GIVEN the terminal height or width is below the split-pane minimum
- WHEN the workspace renders
- THEN the UI switches to the compact fallback layout
- AND the user can still continue the current workflow

#### Scenario: Resize back to a larger terminal

- GIVEN the compact fallback is active
- WHEN the terminal becomes large enough
- THEN the split-pane layout is restored

### Requirement: Remain dependency-light

The system MUST implement the workspace UI without introducing a heavy runtime terminal UI framework.

#### Scenario: Package stays lightweight

- GIVEN the change is merged
- WHEN the project is built and packaged
- THEN the workspace runs without requiring a heavyweight terminal UI library

#### Scenario: Existing terminal behavior remains available

- GIVEN a user relies on the current CLI entrypoints
- WHEN they run a supported command path
- THEN the command remains usable alongside the new workspace UI
