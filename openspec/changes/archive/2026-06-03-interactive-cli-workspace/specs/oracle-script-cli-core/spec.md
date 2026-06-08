# Delta for Oracle Script CLI Core

## MODIFIED Requirements

### Requirement: Preserve command and help access

The system MUST keep existing commands discoverable through help, MUST open the interactive workspace when launched with no arguments, MUST treat `workspace` as the interactive entrypoint, and MUST keep explicit non-interactive commands available for scripts.
(Previously: Help only needed to remain reachable during normal use.)

#### Scenario: Show available commands

- GIVEN the user requests help
- WHEN the CLI renders help output
- THEN the existing commands remain visible and usable

#### Scenario: Help remains reachable during normal use

- GIVEN the user is working in the CLI flow
- WHEN the user requests help
- THEN the CLI shows usage guidance without forcing a restart

#### Scenario: No-args launch opens workspace

- GIVEN the user runs the CLI with no arguments
- WHEN the application starts
- THEN the interactive workspace opens instead of usage text

#### Scenario: Workspace command opens interactive mode

- GIVEN the user runs `workspace`
- WHEN the command is dispatched
- THEN the CLI opens the interactive workspace

## ADDED Requirements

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
