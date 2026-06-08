# Interactive Connection Creation Specification

## Purpose

Provide a form-like terminal flow for creating Oracle and PostgreSQL connections without leaving the workspace.

## Requirements

### Requirement: Start an interactive creation flow

The system MUST present a stepwise wizard for Oracle or PostgreSQL connection creation and MUST allow the user to cancel or go back without saving.

#### Scenario: Create a PostgreSQL connection

- GIVEN the user chooses PostgreSQL creation
- WHEN the form is completed with valid values
- THEN the connection is saved
- AND it becomes available for selection

#### Scenario: Cancel the wizard

- GIVEN the creation flow is open
- WHEN the user cancels or backs out of the wizard
- THEN no connection is saved
- AND the user returns to the workspace

### Requirement: Validate and apply provider-specific defaults

The system MUST validate required fields before saving and MUST apply provider-specific defaults consistently, including PostgreSQL `public` schema when no schema is chosen and ignoring schema for Oracle.

#### Scenario: Reject invalid data

- GIVEN a required field is missing or inconsistent with the selected provider
- WHEN the user attempts to save
- THEN the system rejects the save
- AND shows validation feedback

#### Scenario: Save with defaults

- GIVEN the user creates a PostgreSQL connection without choosing a schema
- WHEN the connection is saved
- THEN `public` is stored when available
- AND Oracle ignores schema values
