# Delta for Connection Persistence

## MODIFIED Requirements

### Requirement: Persist PostgreSQL schema selection

The system MUST persist selected PostgreSQL schema metadata, MUST default to `public` when no schema is stored and `public` is available, MUST preserve that default through the PostgreSQL init flow and later reloads, and MUST ignore schema fields for Oracle profiles.
(Previously: The system MUST persist selected PostgreSQL schema metadata, MUST default to `public` when no schema is stored and `public` is available, and MUST ignore schema fields for Oracle profiles.)

#### Scenario: Save and reload a PostgreSQL schema

- GIVEN the user selects one or more PostgreSQL schemas
- WHEN the connection is saved and reopened
- THEN the selected schemas are restored

#### Scenario: Default schema for migrated profiles

- GIVEN a PostgreSQL profile has no stored schema selection
- WHEN the profile is loaded and `public` exists
- THEN `public` is used as the default
- AND the stored connection state remains usable on reload

#### Scenario: Init without explicit schemas

- GIVEN the user completes PostgreSQL init without providing `--schemas`
- WHEN the connection is saved
- THEN `public` is persisted as the schema selection
- AND reopening the profile keeps `public`
