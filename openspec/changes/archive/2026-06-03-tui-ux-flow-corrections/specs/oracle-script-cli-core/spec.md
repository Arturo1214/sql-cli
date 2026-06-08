# Delta for Oracle Script CLI Core

## MODIFIED Requirements

### Requirement: Preserve command and help access

The system MUST keep existing commands discoverable through help, MUST keep the interactive workspace reachable from no-args launch and the `workspace` command, MUST expose workspace help with Ctrl+H, and MUST keep explicit non-interactive commands available for scripts.
(Previously: help and entrypoints were defined, but raw-workspace help shortcuts were not part of the contract.)

#### Scenario: Show available commands

- GIVEN the user requests help
- WHEN the CLI renders help output
- THEN the existing commands remain visible and usable

#### Scenario: Help remains reachable during normal use

- GIVEN the user is working in the interactive workspace
- WHEN the user presses Ctrl+H
- THEN the CLI shows usage guidance
- AND the workspace can resume afterward

#### Scenario: No-args launch opens workspace

- GIVEN the user runs the CLI with no arguments
- WHEN the application starts
- THEN the interactive workspace opens instead of usage text

#### Scenario: Run a scripted command

- GIVEN a one-shot command is provided explicitly
- WHEN the command executes
- THEN it completes without entering the workspace
