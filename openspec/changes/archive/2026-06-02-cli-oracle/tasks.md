# Tasks: Oracle CLI/TUI for QA Oracle Workflows

## Review Workload Forecast

| Field                   | Value                                                            |
| ----------------------- | ---------------------------------------------------------------- |
| Estimated changed lines | 650-900                                                          |
| 400-line budget risk    | High                                                             |
| Chained PRs recommended | Yes                                                              |
| Suggested split         | PR 1 tests/seams → PR 2 persistence → PR 3 workspace/safety/docs |
| Delivery strategy       | ask-on-risk                                                      |
| Chain strategy          | pending                                                          |

Decision needed before apply: Yes
Chained PRs recommended: Yes
Chain strategy: pending
400-line budget risk: High

### Suggested Work Units

| Unit | Goal                                            | Likely PR | Notes                                                                         |
| ---- | ----------------------------------------------- | --------- | ----------------------------------------------------------------------------- |
| 1    | Add Maven tests, parser, dispatch seams         | PR 1      | Base main; includes RED/GREEN tests for statement selection and command help. |
| 2    | Add protected connection and editor persistence | PR 2      | Depends on PR 1; includes storage and migration tests.                        |
| 3    | Wire workspace, safety guard, runner, README    | PR 3      | Depends on PR 2; includes smoke tests and docs.                               |

## Phase 1: Test Harness and Seams

- [x] 1.1 RED: Add Java 8-compatible JUnit dependency and Surefire setup in `oracle-script-cli/pom.xml`; create failing test skeletons under `oracle-script-cli/src/test/java/com/example/oraclescript/`.
- [x] 1.2 RED: Create `SqlStatementSelectorTest` for current-statement, ignored-later-statement, final-semicolon, quoted-semicolon, and unfinished-trailing-text scenarios.
- [x] 1.3 GREEN: Create `oracle-script-cli/src/main/java/com/example/oraclescript/SqlStatementSelector.java` to satisfy selector tests.
- [x] 1.4 REFACTOR: Extract `CommandDispatcher.java` and update `OracleScriptCli.java` so existing help/commands remain reachable.

## Phase 2: Persistence

- [x] 2.1 RED: Create `ProtectedSecretStoreTest` for encrypt/decrypt round-trip, no direct secret display, and storage-write failure safety.
- [x] 2.2 GREEN: Create `ProtectedSecretStore.java` using Java 8 JCE AES and local key file permissions where supported.
- [x] 2.3 RED: Create `ConnectionRegistryTest` for valid save/load, blank-field rejection, listing without password exposure, and legacy config import.
- [x] 2.4 GREEN: Create `ConnectionRegistry.java`; modify `ConfigStore.java` to load legacy config and delegate named profiles.
- [x] 2.5 RED/GREEN: Create `EditorStateStoreTest` and `EditorStateStore.java` for restoring buffer, bounded history, failed-query history, and output separation.

## Phase 3: Execution and Safety Wiring

- [x] 3.1 RED: Create `SafetyGuardTest` for destructive SQL detection and typed `--confirm-risk YES` enforcement.
- [x] 3.2 GREEN: Create `SafetyGuard.java`; modify `OracleScriptCli.java` to parse `workspace`, `connections`, `validate`, and confirmation flags.
- [x] 3.3 GREEN: Modify `SqlScriptRunner.java` to expose a single-statement execution path while preserving script/export behavior.
- [x] 3.4 RED/GREEN: Add process-level smoke tests for help visibility and workspace current-statement routing without Oracle.

## Phase 4: Verification and Documentation

- [x] 4.1 Run `mvn test` from `oracle-script-cli` and fix failures without widening scope.
- [x] 4.2 Update `oracle-script-cli/README.md` with storage paths, protected secrets, editor history, current-statement rules, and destructive confirmation.
