# Delta for oracle-script-cli-core

## MODIFIED Requirements

### Requirement: Display query results clearly

The system MUST display query results in a readable terminal format with clear success or failure feedback for the active database type.
(Previously: Oracle-only rendering expectations.)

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
(Previously: confirmation behavior was described without database-type coverage.)

#### Scenario: Confirm a delete action

- GIVEN the user initiates a delete or other destructive command
- WHEN the command reaches the confirmation step
- THEN the CLI pauses and asks for confirmation before continuing

#### Scenario: Warn before risky deletion

- GIVEN password re-entry is unavailable in the current flow
- WHEN the user attempts a destructive action
- THEN the CLI shows a strong warning about the deletion risk
- AND the user must explicitly continue

## ADDED Requirements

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
