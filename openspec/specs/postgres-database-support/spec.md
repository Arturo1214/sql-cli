# PostgreSQL Database Support Specification

## Purpose

Support PostgreSQL connections and runtime behavior alongside Oracle without changing the terminal workflow.

## Requirements

### Requirement: Select the database type

The system MUST allow a connection profile to be created or loaded as Oracle or PostgreSQL and MUST preserve the selected type.

#### Scenario: Create a PostgreSQL profile

- GIVEN the user starts a new connection
- WHEN the user selects PostgreSQL
- THEN the profile is marked as PostgreSQL
- AND later sessions use that type

#### Scenario: Keep legacy Oracle profiles

- GIVEN an existing Oracle profile is loaded
- WHEN the user opens it
- THEN it remains Oracle by default

### Requirement: Validate type-specific credentials

The system MUST validate JDBC URL, username, and password rules according to the selected database type before connecting or saving.

#### Scenario: Accept a valid PostgreSQL URL

- GIVEN a PostgreSQL profile with a PostgreSQL JDBC URL and credentials
- WHEN validation runs
- THEN the profile is accepted

#### Scenario: Reject mismatched input

- GIVEN Oracle-specific URL data is entered for a PostgreSQL profile
- WHEN validation runs
- THEN the system rejects the profile with a clear validation error

### Requirement: Discover and select PostgreSQL schemas

The system MUST discover available PostgreSQL schemas, MUST allow the user to select one or more schemas, and MUST default to `public` when it is available and no explicit choice is made.

#### Scenario: Default to public

- GIVEN PostgreSQL exposes the `public` schema
- WHEN the user saves without choosing a schema
- THEN `public` is stored as the default schema

#### Scenario: Save an explicit selection

- GIVEN the user selects multiple PostgreSQL schemas
- WHEN the profile is saved
- THEN the selected schemas are persisted

### Requirement: Keep metadata and query execution database-compatible

The system MUST run metadata commands and SQL execution against the active database type and MUST render results safely and clearly for both Oracle and PostgreSQL.

#### Scenario: List tables on PostgreSQL

- GIVEN an active PostgreSQL connection
- WHEN the user runs `tables`
- THEN PostgreSQL metadata is returned for the selected schema(s)

#### Scenario: Report SQL failure clearly

- GIVEN a query fails on either database
- WHEN execution ends
- THEN the user sees a clear error without exposing secrets

### Requirement: Package both JDBC drivers

The packaged runtime MUST include working JDBC driver support for Oracle and PostgreSQL, and MUST surface missing-driver failures with runtime evidence that automated tests can assert.

#### Scenario: Run against PostgreSQL after packaging

- GIVEN the application is packaged
- WHEN the user connects to PostgreSQL
- THEN the runtime can load the PostgreSQL driver

#### Scenario: Missing driver fails clearly

- GIVEN the required PostgreSQL driver cannot be loaded
- WHEN the user starts a PostgreSQL connection
- THEN the system reports a clear startup or connection error
- AND the failure output includes evidence of the missing-driver cause
