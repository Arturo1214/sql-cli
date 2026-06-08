# Interactive CLI Workspace Specification

## Purpose

Provide a Lanterna GUI2-backed nvim-style interactive workspace for QA users to inspect connections, edit SQL, and run queries without leaving the CLI.

## Requirements

### Requirement: Open an interactive workspace

The system MUST open a Lanterna-backed full-terminal GUI2 workspace when the user starts the CLI without arguments or invokes the `workspace` command, and MUST keep explicit one-shot commands available without forcing the workspace.

#### Scenario: Start from no arguments

- GIVEN the user runs the packaged CLI with no arguments
- WHEN the application starts
- THEN the interactive workspace opens
- AND the full-screen workspace is shown

#### Scenario: Open from workspace command

- GIVEN the user enters the `workspace` command
- WHEN the command is executed
- THEN the same interactive workspace opens

#### Scenario: Run an explicit command

- GIVEN the user provides a one-shot command explicitly
- WHEN the command executes
- THEN it completes without entering the workspace

### Requirement: Manage database connections in the workspace

The system MUST render a left explorer, right SQL editor, bottom results/logs area, and visible footer/status; MUST expose saved connections and connection actions in the explorer; MUST allow Enter to activate the selected connection; and MUST allow `tables`, `describe`, and `indexes` actions from both the editor and the explorer menu.

#### Scenario: Switch connections from the side panel

- GIVEN multiple saved connections exist
- WHEN the user selects another connection in the side panel
- THEN subsequent workspace actions use the selected connection

#### Scenario: Show active connection context

- GIVEN a connection is active
- WHEN the workspace renders
- THEN the header or footer shows the active connection context
- AND the connection type remains visible

#### Scenario: Create a database connection

- GIVEN the user chooses to create a new Oracle or PostgreSQL connection
- WHEN the creation flow completes successfully
- THEN the connection is available for later selection

#### Scenario: Create a PostgreSQL connection with default schema

- GIVEN the user creates a new PostgreSQL connection without choosing a schema
- WHEN the connection is saved
- THEN `public` is stored as the schema when available

#### Scenario: Ignore schema for Oracle

- GIVEN the user creates an Oracle connection with schema values
- WHEN the connection is saved
- THEN the schema selection is not applied to the Oracle profile

### Requirement: Edit and execute the current SQL buffer

The system MUST show the editable SQL buffer in the right pane, MUST render query output in the bottom results pane, MUST keep help and status visible, and MUST execute the current SQL with Ctrl+R while preserving script-friendly command paths.

#### Scenario: Execute the current statement

- GIVEN the buffer contains SQL with multiple statements
- WHEN the user presses Ctrl+R
- THEN the current SQL is executed
- AND the result appears in the bottom pane

#### Scenario: Reject execution with an empty buffer

- GIVEN the buffer is empty
- WHEN the user presses Ctrl+R
- THEN the workspace reports that nothing is ready to execute

#### Scenario: Preserve the buffer across redraws

- GIVEN the user has typed SQL and the screen redraws
- WHEN the workspace refreshes
- THEN the entered buffer remains intact

#### Scenario: Ask for help and exit

- GIVEN the user is inside the workspace
- WHEN the user requests help with Ctrl+H or exits
- THEN the workspace shows usage guidance or terminates cleanly

### Requirement: Navigate the workspace with keyboard shortcuts

The system MUST support WezTerm-safe keyboard navigation using Tab/Shift+Tab, F1/F2/F3/F5, and optional Ctrl shortcuts, and MUST route those keys to the same workspace actions across supported terminals.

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

### Requirement: Prepare the SQL editor for future enhancements

The system MUST isolate editor state and cursor behavior behind an abstraction that can later support syntax highlighting, autocomplete, and correction, while keeping those features deferred.

#### Scenario: Keep the editor plain for now

- GIVEN the user is editing SQL in the workspace
- WHEN the editor renders
- THEN it remains functional as plain text input
- AND advanced assistance is not exposed yet

### Requirement: Handle small terminal sizes gracefully

The system MUST recompute the layout on terminal resize and MUST fall back to a compact readable layout when the terminal is too small to show the full workspace, without losing access to connections, editor content, or results.

#### Scenario: Small terminal fallback

- GIVEN the terminal height or width is below the split-pane minimum
- WHEN the workspace renders
- THEN the UI switches to the compact fallback layout
- AND the user can still continue the current workflow

#### Scenario: Resize back to a larger terminal

- GIVEN the compact fallback is active
- WHEN the terminal becomes large enough
- THEN the full-screen workspace is restored
