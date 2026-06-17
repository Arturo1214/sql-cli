package bo.ahosoft.sqlscript.tui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import bo.ahosoft.sqlscript.cli.*;
import bo.ahosoft.sqlscript.config.*;
import bo.ahosoft.sqlscript.db.*;
import bo.ahosoft.sqlscript.domain.*;
import bo.ahosoft.sqlscript.sql.*;
import bo.ahosoft.sqlscript.tui.*;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.gui2.ActionListBox;
import com.googlecode.lanterna.gui2.BasicWindow;
import com.googlecode.lanterna.gui2.Interactable;
import com.googlecode.lanterna.gui2.Label;
import com.googlecode.lanterna.gui2.Panel;
import com.googlecode.lanterna.gui2.TextBox;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.Arrays;
import org.junit.Test;

public class Gui2WorkspaceLayoutTest {

    @Test
    public void buildsNvimStyleSplitWorkspaceWidgets() {
        WorkspaceDashboardRenderer.DashboardState state = new WorkspaceDashboardRenderer.DashboardState(
            "reporting",
            Arrays.asList("public"),
            "select *\nfrom users",
            Arrays.asList("select 1"),
            "RESULT: 2 rows",
            null,
            Arrays.asList(
                new WorkspaceDashboardRenderer.ConnectionSummary("local", "ORACLE", false),
                new WorkspaceDashboardRenderer.ConnectionSummary("reporting", "POSTGRESQL", true)
            ),
            "Query completed"
        );

        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout().build(state);

        assertEquals("Database Script Workspace", components.window().getTitle());
        assertSame(components.root(), components.window().getComponent());
        assertTrue(components.root() instanceof Panel);
        assertTrue(components.categoryList() instanceof ActionListBox);
        assertTrue(components.actionPane() instanceof ActionListBox);
        assertEquals(7, components.categoryList().getItemCount());
        assertEquals("Connections", components.categoryList().getItemAt(0).toString());
        assertEquals("New Connection", components.categoryList().getItemAt(1).toString());
        assertEquals(2, components.actionPane().getItemCount());
        assertEquals("  [DEV] local [ORACLE]", components.actionPane().getItemAt(0).toString());
        assertEquals("* [DEV] reporting [POSTGRESQL]", components.actionPane().getItemAt(1).toString());
        assertTrue(components.sqlEditor() instanceof TextBox);
        assertEquals("select *\nfrom users", components.sqlEditor().getText());
        assertFalse(components.sqlEditor().isReadOnly());
        assertEquals("RESULT: 2 rows", components.resultsText().getText());
        assertEquals("Status: Query completed | Active: reporting [DEV]", components.statusText().getText());
        assertTrue(components.helpText().getText().contains("Ctrl+R run"));
        assertTrue(components.helpText().getText().contains("F1/? help"));
        assertFalse(components.helpText().getText().contains("Ctrl+H help"));
        assertFalse(components.actionPane().toString().contains("Tables"));
    }

    @Test
    public void buildsDatabaseNeutralSpanishWorkspaceTitle() {
        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout(new TuiMessages(TuiLanguage.SPANISH)).build(
            stateWithConnection()
        );

        assertEquals("Espacio de Scripts DB", components.window().getTitle());
        assertEquals("Espacio de Scripts DB", components.titleText().getText());
    }

    @Test
    public void buildsEmptyStateWithExplicitPlaceholders() {
        WorkspaceDashboardRenderer.DashboardState state = new WorkspaceDashboardRenderer.DashboardState(
            null,
            Arrays.<String>asList(),
            "",
            Arrays.<String>asList(),
            null,
            null,
            Arrays.<WorkspaceDashboardRenderer.ConnectionSummary>asList(),
            null
        );

        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout().build(state);

        assertEquals(7, components.categoryList().getItemCount());
        assertEquals(0, components.actionPane().getItemCount());
        components.selectCategory(1);
        assertEquals("New Connection", components.categoryList().getItemAt(1).toString());
        assertEquals(2, components.actionPane().getItemCount());
        assertEquals("New Oracle connection", components.actionPane().getItemAt(0).toString());
        assertEquals("New PostgreSQL connection", components.actionPane().getItemAt(1).toString());
        assertEquals("", components.sqlEditor().getText());
        assertEquals("No results yet", components.resultsText().getText());
        assertEquals("Status: Ready | Active: none", components.statusText().getText());
    }

    @Test
    public void explorerKeepsVisibleSelectionAtNavigationBoundaries() {
        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout().build(stateWithConnection());
        ActionListBox explorer = components.categoryList();
        explorer.takeFocus();

        for (int i = 0; i < 20; i++) {
            assertEquals(Interactable.Result.HANDLED, explorer.handleInput(new KeyStroke(KeyType.ArrowDown)));
        }
        assertEquals(explorer.getItemCount() - 1, explorer.getSelectedIndex());
        assertTrue(explorer.isFocused());

        for (int i = 0; i < 20; i++) {
            assertEquals(Interactable.Result.HANDLED, explorer.handleInput(new KeyStroke(KeyType.ArrowUp)));
        }
        assertEquals(0, explorer.getSelectedIndex());
        assertTrue(explorer.isFocused());
    }

    @Test
    public void buildsFullscreenLayoutWithoutSmallFixedPreferredSizes() {
        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout()
            .build(stateWithConnection(), Gui2WorkspaceLayout.WorkspaceUiActions.noop(), new TerminalSize(120, 36));

        assertEquals(36, components.categoryList().getPreferredSize().getColumns());
        assertTrue(components.actionPane().getPreferredSize().getColumns() > components.categoryList().getPreferredSize().getColumns());
        assertEquals(120, components.sqlEditor().getPreferredSize().getColumns());
        assertTrue(components.resultsPanel().getPreferredSize().getRows() >= 8);
        assertFalse(new TerminalSize(28, 12).equals(components.actionPane().getPreferredSize()));
        assertFalse(new TerminalSize(60, 12).equals(components.sqlEditor().getPreferredSize()));
        assertTrue(components.helpText().getText().contains("Esc close"));
    }

    @Test
    public void resizesBetweenCompactAndRestoredFullscreenProportions() {
        Gui2WorkspaceLayout layout = new Gui2WorkspaceLayout();
        Gui2WorkspaceLayout.WorkspaceComponents components = layout.build(
            stateWithConnection(),
            Gui2WorkspaceLayout.WorkspaceUiActions.noop(),
            new TerminalSize(120, 36)
        );

        layout.resize(components, new TerminalSize(72, 18));
        assertEquals(72, components.categoryList().getPreferredSize().getColumns());
        assertEquals(72, components.actionPane().getPreferredSize().getColumns());
        assertEquals(72, components.sqlEditor().getPreferredSize().getColumns());
        assertTrue(components.categoryList().getPreferredSize().getRows() >= 4);
        assertTrue(components.actionPane().getPreferredSize().getRows() >= 4);
        assertTrue(components.sqlEditor().getPreferredSize().getRows() >= 6);
        assertTrue(components.resultsPanel().getPreferredSize().getRows() >= 3);

        layout.resize(components, new TerminalSize(160, 48));
        assertEquals(48, components.categoryList().getPreferredSize().getColumns());
        assertTrue(components.actionPane().getPreferredSize().getColumns() > components.categoryList().getPreferredSize().getColumns());
        assertEquals(160, components.sqlEditor().getPreferredSize().getColumns());
        assertTrue(components.sqlEditor().getPreferredSize().getRows() >= 24);
        assertTrue(components.resultsPanel().getPreferredSize().getRows() >= 12);
    }

    @Test
    public void keepsMainPanePreferredSizesWithinNarrowTerminalBudget() {
        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout()
            .build(stateWithConnection(), Gui2WorkspaceLayout.WorkspaceUiActions.noop(), new TerminalSize(44, 16));

        assertPaneSizesFit(components, 44);
        assertEquals(44, components.categoryList().getPreferredSize().getColumns());
        assertEquals(44, components.actionPane().getPreferredSize().getColumns());
        assertEquals(44, components.sqlEditor().getPreferredSize().getColumns());
        assertEquals(components.resultsPanel().getPreferredSize().getColumns(), components.resultsText().getPreferredSize().getColumns());
    }

    @Test
    public void longResultTextIsBoundedToResultsPaneWidth() {
        WorkspaceDashboardRenderer.DashboardState state = new WorkspaceDashboardRenderer.DashboardState(
            "reporting",
            Arrays.asList("public"),
            "select 1",
            Arrays.<String>asList(),
            "this_is_a_long_result_value_that_must_not_force_the_results_pane_to_grow_past_the_editor_width",
            null,
            Arrays.asList(new WorkspaceDashboardRenderer.ConnectionSummary("reporting", "POSTGRESQL", true)),
            "Ready"
        );

        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout()
            .build(state, Gui2WorkspaceLayout.WorkspaceUiActions.noop(), new TerminalSize(72, 18));

        assertTrue(components.resultsText().getPreferredSize().getColumns() <= components.resultsPanel().getPreferredSize().getColumns());
    }

    @Test
    public void editorAndResultsUseAvailableWideTerminalColumns() {
        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout()
            .build(stateWithConnection(), Gui2WorkspaceLayout.WorkspaceUiActions.noop(), new TerminalSize(200, 48));

        assertEquals(60, components.categoryList().getPreferredSize().getColumns());
        assertEquals(140, components.actionPane().getPreferredSize().getColumns());
        assertEquals(200, components.sqlEditor().getPreferredSize().getColumns());
        assertEquals(200, components.resultsPanel().getPreferredSize().getColumns());
        assertEquals(components.sqlEditor().getPreferredSize().getColumns(), components.resultsPanel().getPreferredSize().getColumns());
        assertEquals(components.resultsPanel().getPreferredSize().getColumns(), components.resultsText().getPreferredSize().getColumns());
    }

    @Test
    public void categorizedMenuGroupsKeyboardAccessibleSupportWorkflowActions() {
        RecordingActions actions = new RecordingActions();
        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout().build(stateWithConnection(), actions);

        components.selectCategory(3);
        components.actionPane().runSelectedItem();
        components.selectCategory(5);
        components.actionPane().setSelectedIndex(0);
        components.actionPane().runSelectedItem();
        components.actionPane().setSelectedIndex(1);
        components.actionPane().runSelectedItem();
        components.selectCategory(4);
        components.actionPane().setSelectedIndex(0);
        components.actionPane().runSelectedItem();
        components.actionPane().setSelectedIndex(1);
        components.actionPane().runSelectedItem();

        assertEquals("load,save-library,open-library,current,all", actions.calls);
        assertEquals("SQL Files", components.categoryList().getItemAt(3).toString());
        assertEquals("Query Library", components.categoryList().getItemAt(5).toString());
        assertEquals("Results Export", components.categoryList().getItemAt(4).toString());
    }

    @Test
    public void categorizedMenuSeparatesNewConnectionActionsFromSavedConnections() {
        RecordingActions actions = new RecordingActions();
        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout().build(stateWithConnection(), actions);

        components.selectCategory(0);
        assertEquals(1, components.actionPane().getItemCount());
        assertEquals("* [DEV] reporting [POSTGRESQL]", components.actionPane().getItemAt(0).toString());

        components.selectCategory(1);
        assertEquals("New Connection", components.categoryList().getItemAt(1).toString());
        assertEquals(2, components.actionPane().getItemCount());
        assertEquals("New Oracle connection", components.actionPane().getItemAt(0).toString());
        assertEquals("New PostgreSQL connection", components.actionPane().getItemAt(1).toString());
        components.actionPane().setSelectedIndex(0);
        components.actionPane().runSelectedItem();
        components.actionPane().setSelectedIndex(1);
        components.actionPane().runSelectedItem();

        assertEquals("new-ORACLE,new-POSTGRESQL", actions.calls);
    }

    @Test
    public void categorizedMenuIncludesKeyboardActionsForSelectedConnection() {
        RecordingActions actions = new RecordingActions();
        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout().build(stateWithConnection(), actions);

        components.selectCategory(2);
        components.actionPane().setSelectedIndex(0);
        components.actionPane().runSelectedItem();
        components.actionPane().setSelectedIndex(1);
        components.actionPane().runSelectedItem();
        components.actionPane().setSelectedIndex(2);
        components.actionPane().runSelectedItem();

        assertEquals("edit,test,delete", actions.calls);
        assertEquals("Edit selected connection", components.actionPane().getItemAt(0).toString());
        assertEquals("Test selected connection", components.actionPane().getItemAt(1).toString());
        assertEquals("Delete selected connection", components.actionPane().getItemAt(2).toString());
    }

    @Test
    public void stackedActiveLayoutGivesEditorResultsAndFooterFullTerminalWidth() {
        Gui2WorkspaceLayout.WorkspaceComponents components = new Gui2WorkspaceLayout()
            .build(stateWithConnection(), Gui2WorkspaceLayout.WorkspaceUiActions.noop(), new TerminalSize(143, 40));

        assertEquals(143, components.root().getPreferredSize().getColumns());
        assertEquals(42, components.categoryList().getPreferredSize().getColumns());
        assertEquals(101, components.actionPane().getPreferredSize().getColumns());
        assertEquals(143, components.sqlEditor().getPreferredSize().getColumns());
        assertEquals(143, components.resultsPanel().getPreferredSize().getColumns());
        assertEquals(143, components.resultsText().getPreferredSize().getColumns());
        assertTrue(
            components.statusText().getPreferredSize().getColumns() == 0 || components.statusText().getPreferredSize().getColumns() == 143
        );
        assertTrue(
            components.helpText().getPreferredSize().getColumns() == 0 || components.helpText().getPreferredSize().getColumns() == 143
        );
    }

    private static WorkspaceDashboardRenderer.DashboardState stateWithConnection() {
        return new WorkspaceDashboardRenderer.DashboardState(
            "reporting",
            Arrays.asList("public"),
            "select * from users",
            Arrays.asList("select 1"),
            "RESULT: 2 rows",
            null,
            Arrays.asList(new WorkspaceDashboardRenderer.ConnectionSummary("reporting", "POSTGRESQL", true)),
            "Ready"
        );
    }

    private static final class RecordingActions implements Gui2WorkspaceLayout.WorkspaceUiActions {

        private String calls = "";

        public void selectConnection(int index) {}

        public void openConnectionDialog(DatabaseType databaseType) {
            calls = append(calls, "new-" + databaseType.name());
        }

        public void switchLanguage() {}

        public void openSqlFileDialog() {
            calls = append(calls, "load");
        }

        public void openSaveQueryDialog() {
            calls = append(calls, "save-library");
        }

        public void openQueryLibraryDialog() {
            calls = append(calls, "open-library");
        }

        public void openExportDialog(ExportScope scope) {
            calls = append(calls, scope == ExportScope.CURRENT_PAGE ? "current" : "all");
        }

        public void editSelectedConnection() {
            calls = append(calls, "edit");
        }

        public void testSelectedConnection() {
            calls = append(calls, "test");
        }

        public void deleteSelectedConnection() {
            calls = append(calls, "delete");
        }

        public boolean handleWorkspaceKeyStroke(KeyStroke keyStroke) {
            return false;
        }

        private static String append(String current, String next) {
            return current.length() == 0 ? next : current + "," + next;
        }
    }

    private static void assertPaneSizesFit(Gui2WorkspaceLayout.WorkspaceComponents components, int terminalColumns) {
        int explorerColumns = components.categoryList().getPreferredSize().getColumns();
        int actionColumns = components.actionPane().getPreferredSize().getColumns();
        int rightColumns = components.sqlEditor().getPreferredSize().getColumns();
        assertTrue("explorer width should fit terminal", explorerColumns <= terminalColumns);
        assertTrue("action width should fit terminal", actionColumns <= terminalColumns);
        assertTrue("editor width should fit terminal", rightColumns <= terminalColumns);
        assertEquals(rightColumns, components.resultsPanel().getPreferredSize().getColumns());
    }
}
