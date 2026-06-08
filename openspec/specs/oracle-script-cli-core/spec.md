# Oracle Script CLI Core Specification

## Purpose

Keep the terminal QA workflow lightweight, discoverable, and safe while preserving existing CLI access.

## Requirements

### Requirement: Preserve command and help access

The system MUST keep existing commands discoverable through help, MUST open the interactive workspace when launched with no arguments, MUST treat `workspace` as the interactive entrypoint, MUST expose workspace help with Ctrl+H, and MUST keep explicit non-interactive commands available for scripts.

#### Scenario: Show available commands

- GIVEN the user requests help
- WHEN the CLI renders help output
- THEN the existing commands remain visible and usable

#### Scenario: Help remains reachable during normal use

- GIVEN the user is working in the CLI flow
- WHEN the user presses Ctrl+H
- THEN the CLI shows usage guidance without forcing a restart

#### Scenario: No-args launch opens workspace

- GIVEN the user runs the CLI with no arguments
- WHEN the application starts
- THEN the interactive workspace opens instead of usage text

#### Scenario: Workspace command opens interactive mode

- GIVEN the user runs `workspace`
- WHEN the command is dispatched
- THEN the CLI opens the interactive workspace

### Requirement: Preserve explicit one-shot execution

The system MUST keep a non-interactive execution path for script automation and MUST not require the interactive workspace for one-shot commands.

#### Scenario: Run a scripted command

- GIVEN a one-shot command is provided explicitly
- WHEN the command executes
- THEN it completes without entering the workspace

#### Scenario: Automation stays non-interactive

- GIVEN the CLI is invoked from a script with an explicit command
- WHEN the command runs
- THEN the output remains script-friendly and terminates

### Requirement: Display query results clearly

The system MUST display query results in a readable terminal format with clear success or failure feedback for the active database type.

#### Scenario: Show successful results

- GIVEN a query returns rows on Oracle or PostgreSQL
- WHEN execution completes
- THEN the results are displayed with readable structure

#### Scenario: Show failures clearly

- GIVEN a query execution fails
- WHEN the failure is reported
- THEN the user sees a clear error message

### Requirement: Require confirmation for destructive actions

The system MUST require explicit confirmation before any destructive action in Oracle and PostgreSQL sessions and SHOULD re-prompt for the password when security-sensitive confirmation is needed; if re-prompting is not possible, the system MUST show a clear warning and require typed confirmation.

#### Scenario: Confirm a delete action

- GIVEN the user initiates a delete or other destructive command
- WHEN the command reaches the confirmation step
- THEN the CLI pauses and asks for confirmation before continuing

#### Scenario: Warn before risky deletion

- GIVEN password re-entry is unavailable in the current flow
- WHEN the user attempts a destructive action
- THEN the CLI shows a strong warning about the deletion risk
- AND the user must explicitly continue

### Requirement: Select the active database type

The system MUST let the user choose Oracle or PostgreSQL in the CLI workflow and MUST use that choice for subsequent commands.

#### Scenario: Start with PostgreSQL

- GIVEN the user opens the CLI and selects a PostgreSQL connection
- WHEN later commands run
- THEN the CLI stays on PostgreSQL behavior

### Requirement: Route metadata commands by provider

The system MUST route `tables`, `describe`, and related metadata commands to the selected Oracle or PostgreSQL provider.

#### Scenario: Run tables on PostgreSQL

- GIVEN the active connection is PostgreSQL
- WHEN the user runs `tables`
- THEN PostgreSQL metadata is returned

#### Scenario: Run describe on Oracle

- GIVEN the active connection is Oracle
- WHEN the user runs `describe`
- THEN Oracle metadata is returned

### Requirement: Keep the workflow lightweight

The system MUST remain usable for terminal-only QA staff with minimal steps and no graphical dependency.

#### Scenario: Complete a basic QA flow

- GIVEN a server-only user with terminal access
- WHEN they connect, inspect history, run a statement, and review results
- THEN the workflow completes without requiring a GUI
