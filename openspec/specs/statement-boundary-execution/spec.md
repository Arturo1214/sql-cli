# Statement Boundary Execution Specification

## Purpose

Execute only the current SQL statement using cursor-aware semicolon boundaries.

## Requirements

### Requirement: Execute the current statement only

The system MUST execute the SQL statement at the current cursor boundary and MUST NOT run the full editor buffer when multiple statements are present.

#### Scenario: Run the current statement

- GIVEN the editor contains multiple semicolon-delimited statements
- WHEN the user executes from the current cursor position
- THEN only the current statement is sent to the database

#### Scenario: Ignore later statements

- GIVEN the cursor is inside the first statement of a multi-statement buffer
- WHEN the user executes
- THEN statements after the current boundary are not executed

### Requirement: Preserve semicolon-aware boundaries

The system SHOULD treat a final semicolon as the end of the current statement and SHOULD avoid splitting within the selected boundary.

#### Scenario: Final semicolon ends execution

- GIVEN the current SQL ends with a semicolon
- WHEN the user executes the statement
- THEN the statement executes once

#### Scenario: Incomplete trailing text is not executed as another statement

- GIVEN the buffer contains unfinished text after the current statement
- WHEN the user executes
- THEN the unfinished text is not included in the execution request
