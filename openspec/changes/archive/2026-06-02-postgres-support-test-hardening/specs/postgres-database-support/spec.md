# Delta for PostgreSQL Database Support

## MODIFIED Requirements

### Requirement: Package both JDBC drivers

The packaged runtime MUST include working JDBC driver support for Oracle and PostgreSQL, and MUST surface missing-driver failures with runtime evidence that automated tests can assert.
(Previously: The packaged runtime MUST include working JDBC driver support for Oracle and PostgreSQL.)

#### Scenario: Run against PostgreSQL after packaging

- GIVEN the application is packaged
- WHEN the user connects to PostgreSQL
- THEN the runtime can load the PostgreSQL driver

#### Scenario: Missing driver fails clearly

- GIVEN the required PostgreSQL driver cannot be loaded
- WHEN the user starts a PostgreSQL connection
- THEN the system reports a clear startup or connection error
- AND the failure output includes evidence of the missing-driver cause
