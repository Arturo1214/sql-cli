# Tasks: Fullscreen DB TUI UX

## Review Workload Forecast

| Field                   | Value                                                                     |
| ----------------------- | ------------------------------------------------------------------------- |
| Estimated changed lines | 650-900                                                                   |
| 400-line budget risk    | High                                                                      |
| Chained PRs recommended | Yes                                                                       |
| Suggested split         | PR 1 layout/resize → PR 2 keybindings/metadata → PR 3 wizard/docs/package |
| Delivery strategy       | ask-on-risk with user-approved continuation                               |
| Chain strategy          | stacked-to-main                                                           |

Decision needed before apply: No
Chained PRs recommended: Yes
Chain strategy: stacked-to-main
400-line budget risk: High

### Suggested Work Units

| Unit | Goal                                                | Likely PR | Notes                                                      |
| ---- | --------------------------------------------------- | --------- | ---------------------------------------------------------- |
| 1    | Full-screen shell and responsive layout             | PR 1      | Base `main`; include layout/terminal tests.                |
| 2    | Focus, shortcuts, metadata, execution routing       | PR 2      | Base PR 1 branch; include controller tests.                |
| 3    | Connection wizard, docs, smoke/package verification | PR 3      | Base PR 2 branch; include dialog tests and README updates. |

## Phase 1: RED Layout and Resize Tests

- [x] 1.1 In `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2TerminalWorkspaceTest.java`, add failing tests for `Window.Hint.FULL_SCREEN`, clean stop, and resize hook invocation.
- [x] 1.2 In `oracle-script-cli/src/test/java/com/example/oraclescript/Gui2WorkspaceLayoutTest.java`, add failing tests for full, compact, restored resize, GUI2 proportions, header, footer, explorer, editor, and results panes.

## Phase 2: GREEN Fullscreen Layout

- [x] 2.1 Update `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2TerminalWorkspace.java` to create a full-screen `BasicWindow`, poll resize, call controller resize, and stop `Screen` safely.
- [x] 2.2 Update `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2WorkspaceLayout.java` to compute left/editor/results proportions from terminal size and preserve compact fallback.
- [x] 2.3 Refactor layout constants/helpers in `Gui2WorkspaceLayout.java` only after tests pass; keep fixed `60x12`/`28x12` preferred sizes removed.

## Phase 3: RED Controller Shortcut and Metadata Tests

- [x] 3.1 In `Gui2WorkspaceControllerTest.java`, add failing tests for Tab/Shift+Tab, F1/Ctrl+H, F2/Ctrl+M, F3/Ctrl+L, F5/Ctrl+R, and resize refresh.
- [x] 3.2 In `Gui2WorkspaceControllerTest.java`, add failing tests for `tables`, `describe`, and `indexes` from editor commands and explorer menu using the active connection.
- [x] 3.3 In `Gui2WorkspaceControllerTest.java`, add failing tests for current SQL execution and empty-buffer rejection.

## Phase 4: GREEN Controller Routing

- [x] 4.1 Update `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2WorkspaceController.java` to centralize focus cycling, shortcut dispatch, resize refresh, SQL execution, and status updates.
- [x] 4.2 Update `Gui2WorkspaceController.java` and, only if needed, `oracle-script-cli/src/main/java/com/example/oraclescript/WorkspaceCommand.java` to normalize editor metadata parsing.
- [x] 4.3 Wire explorer metadata actions in `Gui2WorkspaceController.java` without moving business logic out of `InteractiveWorkspace.Session`.

## Phase 5: RED Connection Wizard Tests

- [x] 5.1 In `Gui2ConnectionDialogTest.java`, add failing tests for PostgreSQL save, cancel/back without save, required-field validation, and visible feedback.
- [x] 5.2 In `Gui2ConnectionDialogTest.java`, add failing tests for PostgreSQL `public` schema default and Oracle schema ignore.

## Phase 6: GREEN Wizard, Docs, Verification

- [x] 6.1 Update `oracle-script-cli/src/main/java/com/example/oraclescript/Gui2ConnectionDialog.java` with provider step, fields, validation feedback, Save, Cancel, and Back behavior.
- [x] 6.2 Connect wizard results from `Gui2WorkspaceController.java` to existing connection persistence and refresh the explorer selection.
- [x] 6.3 Update `oracle-script-cli/README.md` with full-screen GUI2 shortcuts, metadata commands, connection wizard, and WezTerm smoke steps.
- [x] 6.4 Verify from `oracle-script-cli`: `mvn test`, then `mvn package`; adjust `oracle-script-cli/pom.xml` only if package smoke exposes a packaging regression.
