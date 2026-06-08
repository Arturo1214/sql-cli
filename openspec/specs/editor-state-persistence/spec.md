# Editor State Persistence Specification

## Purpose

Persist SQL editor state so QA users can resume work without losing query history.

## Requirements

### Requirement: Persist editor content and history

The system MUST persist query editor content and recent SQL history across CLI sessions.

#### Scenario: Restore prior editor state

- GIVEN the user previously entered SQL in the editor
- WHEN the user starts a new CLI session
- THEN the saved editor content or history is restored or offered for reuse

#### Scenario: Preserve multiple entries

- GIVEN the user runs several queries in one session
- WHEN the session ends and later restarts
- THEN the recent query history remains available

### Requirement: Keep persistence separate from execution output

The system MUST store editor state independently from result output.

#### Scenario: Save a query without saving results

- GIVEN the user edits SQL but does not execute it
- WHEN the session is persisted
- THEN the editor text is saved
- AND no result output is required for restore

#### Scenario: History remains usable after errors

- GIVEN a query execution fails
- WHEN the user returns to the editor
- THEN the failed query is still available in history for correction
