# Delta for connection-persistence

## MODIFIED Requirements

### Requirement: Register and validate connections

The system MUST allow users to register named Oracle or PostgreSQL connections and MUST validate the required fields according to the selected database type before saving.
(Previously: Oracle-only named connections with a single field set.)

#### Scenario: Save a valid PostgreSQL connection

- GIVEN the user provides a PostgreSQL name, URL, username, and password
- WHEN the user saves the connection
- THEN the connection is stored and available for later selection

#### Scenario: Reject incomplete or mismatched data

- GIVEN a required field is missing or the URL does not match the selected database type
- WHEN the user attempts to save the connection
- THEN the system rejects the save and shows a validation error

### Requirement: Protect stored secrets

The system MUST protect stored passwords in local connection storage, SHOULD avoid plain-text persistence, and MUST continue to read legacy Oracle profiles without requiring migration before use.
(Previously: Oracle-only secret protection.)

#### Scenario: Reload a saved connection

- GIVEN a connection was saved earlier
- WHEN the user lists or selects saved connections
- THEN the connection metadata is available
- AND the password remains protected from direct display

#### Scenario: Load a legacy Oracle profile safely

- GIVEN an older Oracle profile has no database type or schema fields
- WHEN the user opens it
- THEN the profile is treated as Oracle
- AND the missing fields do not block use

## ADDED Requirements

### Requirement: Persist PostgreSQL schema selection

The system MUST persist selected PostgreSQL schema metadata, MUST default to `public` when no schema is stored and `public` is available, and MUST ignore schema fields for Oracle profiles.

#### Scenario: Save and reload a PostgreSQL schema

- GIVEN the user selects one or more PostgreSQL schemas
- WHEN the connection is saved and reopened
- THEN the selected schemas are restored

#### Scenario: Default schema for migrated profiles

- GIVEN a PostgreSQL profile has no stored schema selection
- WHEN the profile is loaded and `public` exists
- THEN `public` is used as the default
