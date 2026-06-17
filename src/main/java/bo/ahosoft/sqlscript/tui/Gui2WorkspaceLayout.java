package bo.ahosoft.sqlscript.tui;

import bo.ahosoft.sqlscript.cli.*;
import bo.ahosoft.sqlscript.config.*;
import bo.ahosoft.sqlscript.db.*;
import bo.ahosoft.sqlscript.domain.*;
import bo.ahosoft.sqlscript.sql.*;
import bo.ahosoft.sqlscript.tui.*;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.gui2.ActionListBox;
import com.googlecode.lanterna.gui2.BasicWindow;
import com.googlecode.lanterna.gui2.Direction;
import com.googlecode.lanterna.gui2.Interactable;
import com.googlecode.lanterna.gui2.Label;
import com.googlecode.lanterna.gui2.LinearLayout;
import com.googlecode.lanterna.gui2.Panel;
import com.googlecode.lanterna.gui2.TextBox;
import com.googlecode.lanterna.gui2.Window;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Gui2WorkspaceLayout {

    private static final TerminalSize DEFAULT_TERMINAL_SIZE = new TerminalSize(120, 36);
    private static final int COMPACT_WIDTH = 80;
    private static final int COMPACT_HEIGHT = 24;
    private static final int CHROME_ROWS = 6;
    private static final int MIN_CONTENT_ROWS = 12;
    private TuiMessages messages;

    public Gui2WorkspaceLayout() {
        this(new TuiMessages(TuiLanguage.ENGLISH));
    }

    public Gui2WorkspaceLayout(TuiMessages messages) {
        this.messages = messages == null ? new TuiMessages(TuiLanguage.ENGLISH) : messages;
    }

    public void setMessages(TuiMessages messages) {
        this.messages = messages == null ? new TuiMessages(TuiLanguage.ENGLISH) : messages;
    }

    public WorkspaceComponents build(WorkspaceDashboardRenderer.DashboardState state) {
        return build(state, WorkspaceUiActions.noop());
    }

    public WorkspaceComponents build(WorkspaceDashboardRenderer.DashboardState state, WorkspaceUiActions actions) {
        return build(state, actions, DEFAULT_TERMINAL_SIZE);
    }

    public WorkspaceComponents build(
        WorkspaceDashboardRenderer.DashboardState state,
        WorkspaceUiActions actions,
        TerminalSize terminalSize
    ) {
        LayoutSize layoutSize = LayoutSize.from(terminalSize);
        BasicWindow window = windowFor(actions);
        window.setHints(java.util.Arrays.asList(Window.Hint.FULL_SCREEN));
        window.setCloseWindowWithEscape(true);

        List<NavigationCategory> navigation = navigationFor(state, actions);
        ActionListBox categoryList = new ClampedActionListBox(layoutSize.categorySize());
        ActionListBox actionPane = new ClampedActionListBox(layoutSize.actionSize());
        Panel navigationPanel = navigationPanelFor(categoryList, actionPane, layoutSize);
        populateNavigation(categoryList, actionPane, navigation);
        TextBox sqlEditor = new TextBox(layoutSize.editorSize(), valueOrEmpty(state.buffer()), TextBox.Style.MULTI_LINE);
        sqlEditor.setCaretWarp(false);
        sqlEditor.setHorizontalFocusSwitching(false);
        sqlEditor.setVerticalFocusSwitching(false);
        Label resultsText = new Label(resultText(state, messages));
        resultsText.setLabelWidth(Integer.valueOf(layoutSize.resultsTextSize().getColumns()));
        resultsText.setPreferredSize(layoutSize.resultsTextSize());
        Label statusText = new Label(messages.statusText(state));
        statusText.setPreferredSize(layoutSize.footerSize());
        Label helpText = new Label(messages.helpHint());
        helpText.setPreferredSize(layoutSize.footerSize());

        Panel editorPanel = new Panel(new LinearLayout(Direction.VERTICAL));
        Label editorTitle = new Label(messages.sqlEditorTitle());
        editorPanel.addComponent(editorTitle);
        editorPanel.addComponent(sqlEditor);

        Panel resultsPanel = new Panel(new LinearLayout(Direction.VERTICAL));
        resultsPanel.setPreferredSize(layoutSize.resultsSize());
        Label resultsTitle = new Label(messages.resultsLogsTitle());
        resultsPanel.addComponent(resultsTitle);
        resultsPanel.addComponent(resultsText);

        Panel root = new Panel(new LinearLayout(Direction.VERTICAL));
        Label titleText = new Label(messages.windowTitle());
        titleText.setPreferredSize(layoutSize.footerSize());
        root.addComponent(titleText);
        root.addComponent(navigationPanel);
        root.addComponent(editorPanel);
        root.addComponent(resultsPanel);
        root.addComponent(statusText);
        root.addComponent(helpText);
        root.setPreferredSize(layoutSize.rootSize());

        window.setComponent(root);
        return new WorkspaceComponents(
            window,
            root,
            navigationPanel,
            categoryList,
            actionPane,
            navigation,
            sqlEditor,
            resultsPanel,
            resultsText,
            statusText,
            helpText,
            titleText,
            editorTitle,
            resultsTitle
        );
    }

    public void resize(WorkspaceComponents components, TerminalSize terminalSize) {
        LayoutSize layoutSize = LayoutSize.from(terminalSize);
        components.root().setPreferredSize(layoutSize.rootSize());
        components.navigationPanel().setPreferredSize(layoutSize.navigationSize());
        components.categoryList().setPreferredSize(layoutSize.categorySize());
        components.actionPane().setPreferredSize(layoutSize.actionSize());
        components.sqlEditor().setPreferredSize(layoutSize.editorSize());
        components.resultsPanel().setPreferredSize(layoutSize.resultsSize());
        components.resultsText().setLabelWidth(Integer.valueOf(layoutSize.resultsTextSize().getColumns()));
        components.resultsText().setPreferredSize(layoutSize.resultsTextSize());
        components.statusText().setPreferredSize(layoutSize.footerSize());
        components.helpText().setPreferredSize(layoutSize.footerSize());
        components.titleText().setPreferredSize(layoutSize.footerSize());
        components.window().invalidate();
    }

    private BasicWindow windowFor(final WorkspaceUiActions actions) {
        return new BasicWindow(messages.windowTitle()) {
            @Override
            public boolean handleInput(KeyStroke keyStroke) {
                if (actions.handleWorkspaceKeyStroke(keyStroke)) {
                    return true;
                }
                return super.handleInput(keyStroke);
            }
        };
    }

    private Panel navigationPanelFor(ActionListBox categoryList, ActionListBox actionPane, LayoutSize layoutSize) {
        Panel panel = new Panel(new LinearLayout(layoutSize.compact() ? Direction.VERTICAL : Direction.HORIZONTAL));
        panel.setPreferredSize(layoutSize.navigationSize());
        panel.addComponent(categoryList);
        panel.addComponent(actionPane);
        return panel;
    }

    private void populateNavigation(
        final ActionListBox categoryList,
        final ActionListBox actionPane,
        final List<NavigationCategory> navigation
    ) {
        categoryList.clearItems();
        int index = 0;
        for (final NavigationCategory category : navigation) {
            final int selectedIndex = index;
            categoryList.addItem(
                category.label(),
                new Runnable() {
                    public void run() {
                        selectCategory(categoryList, actionPane, navigation, selectedIndex);
                    }
                }
            );
            index++;
        }
        selectCategory(categoryList, actionPane, navigation, 0);
    }

    private void selectCategory(ActionListBox categoryList, ActionListBox actionPane, List<NavigationCategory> navigation, int index) {
        if (navigation.isEmpty()) {
            actionPane.clearItems();
            return;
        }
        int selectedIndex = Math.max(0, Math.min(index, navigation.size() - 1));
        categoryList.setSelectedIndex(selectedIndex);
        populateActionPane(actionPane, navigation.get(selectedIndex));
    }

    private void refreshSelectedCategory(ActionListBox categoryList, ActionListBox actionPane, List<NavigationCategory> navigation) {
        selectCategory(categoryList, actionPane, navigation, categoryList.getSelectedIndex());
    }

    private void populateActionPane(ActionListBox actionPane, NavigationCategory category) {
        actionPane.clearItems();
        for (NavigationAction action : category.actions()) {
            actionPane.addItem(action.label(), action.callback());
        }
        if (actionPane.getItemCount() > 0) {
            actionPane.setSelectedIndex(0);
        }
    }

    private List<NavigationCategory> navigationFor(WorkspaceDashboardRenderer.DashboardState state, WorkspaceUiActions actions) {
        List<NavigationCategory> categories = new ArrayList<NavigationCategory>();
        categories.add(new NavigationCategory(CategoryKey.CONNECTIONS, messages.categoryConnections(), connectionActions(state, actions)));
        categories.add(new NavigationCategory(CategoryKey.NEW_CONNECTION, messages.categoryNewConnection(), newConnectionActions(actions)));
        categories.add(
            new NavigationCategory(
                CategoryKey.CONNECTION_ACTIONS,
                messages.categoryConnectionActions(),
                selectedConnectionActions(state, actions)
            )
        );
        categories.add(new NavigationCategory(CategoryKey.SQL_FILES, messages.categorySqlFiles(), sqlFileActions(actions)));
        categories.add(new NavigationCategory(CategoryKey.RESULTS_EXPORT, messages.categoryResultsExport(), exportActions(actions)));
        categories.add(new NavigationCategory(CategoryKey.QUERY_LIBRARY, messages.categoryQueryLibrary(), queryLibraryActions(actions)));
        categories.add(new NavigationCategory(CategoryKey.SETTINGS_HELP, messages.categorySettingsHelp(), settingsActions(actions)));
        return Collections.unmodifiableList(categories);
    }

    private List<NavigationAction> connectionActions(WorkspaceDashboardRenderer.DashboardState state, WorkspaceUiActions actions) {
        List<NavigationAction> actionsList = new ArrayList<NavigationAction>();
        List<WorkspaceDashboardRenderer.ConnectionSummary> connections = state.connections();
        int index = 0;
        for (WorkspaceDashboardRenderer.ConnectionSummary connection : connections) {
            final int selectedIndex = index;
            actionsList.add(
                new NavigationAction(
                    connectionLabel(connection),
                    new Runnable() {
                        public void run() {
                            actions.selectConnection(selectedIndex);
                        }
                    },
                    Integer.valueOf(selectedIndex)
                )
            );
            index++;
        }
        return Collections.unmodifiableList(actionsList);
    }

    private List<NavigationAction> newConnectionActions(final WorkspaceUiActions actions) {
        List<NavigationAction> actionsList = new ArrayList<NavigationAction>();
        actionsList.add(new NavigationAction(messages.newOracleConnection(), dialogAction(actions, DatabaseType.ORACLE), null));
        actionsList.add(new NavigationAction(messages.newPostgresqlConnection(), dialogAction(actions, DatabaseType.POSTGRESQL), null));
        return Collections.unmodifiableList(actionsList);
    }

    private List<NavigationAction> selectedConnectionActions(
        WorkspaceDashboardRenderer.DashboardState state,
        final WorkspaceUiActions actions
    ) {
        if (state.connections().isEmpty()) {
            return Collections.emptyList();
        }
        List<NavigationAction> actionsList = new ArrayList<NavigationAction>();
        actionsList.add(
            new NavigationAction(
                messages.editSelectedConnectionAction(),
                new Runnable() {
                    public void run() {
                        actions.editSelectedConnection();
                    }
                },
                null
            )
        );
        actionsList.add(
            new NavigationAction(
                messages.testSelectedConnectionAction(),
                new Runnable() {
                    public void run() {
                        actions.testSelectedConnection();
                    }
                },
                null
            )
        );
        actionsList.add(
            new NavigationAction(
                messages.deleteSelectedConnectionAction(),
                new Runnable() {
                    public void run() {
                        actions.deleteSelectedConnection();
                    }
                },
                null
            )
        );
        return Collections.unmodifiableList(actionsList);
    }

    private List<NavigationAction> sqlFileActions(final WorkspaceUiActions actions) {
        return Collections.singletonList(
            new NavigationAction(
                messages.loadSqlFileAction(),
                new Runnable() {
                    public void run() {
                        actions.openSqlFileDialog();
                    }
                },
                null
            )
        );
    }

    private List<NavigationAction> queryLibraryActions(final WorkspaceUiActions actions) {
        List<NavigationAction> actionsList = new ArrayList<NavigationAction>();
        actionsList.add(
            new NavigationAction(
                messages.saveQueryToLibraryAction(),
                new Runnable() {
                    public void run() {
                        actions.openSaveQueryDialog();
                    }
                },
                null
            )
        );
        actionsList.add(
            new NavigationAction(
                messages.openQueryLibraryAction(),
                new Runnable() {
                    public void run() {
                        actions.openQueryLibraryDialog();
                    }
                },
                null
            )
        );
        return Collections.unmodifiableList(actionsList);
    }

    private List<NavigationAction> exportActions(final WorkspaceUiActions actions) {
        List<NavigationAction> actionsList = new ArrayList<NavigationAction>();
        actionsList.add(
            new NavigationAction(
                messages.exportCurrentPageAction(),
                new Runnable() {
                    public void run() {
                        actions.openExportDialog(ExportScope.CURRENT_PAGE);
                    }
                },
                null
            )
        );
        actionsList.add(
            new NavigationAction(
                messages.exportAllPagesAction(),
                new Runnable() {
                    public void run() {
                        actions.openExportDialog(ExportScope.ALL_PAGES);
                    }
                },
                null
            )
        );
        return Collections.unmodifiableList(actionsList);
    }

    private List<NavigationAction> settingsActions(final WorkspaceUiActions actions) {
        return Collections.singletonList(
            new NavigationAction(
                messages.languageAction(),
                new Runnable() {
                    public void run() {
                        actions.switchLanguage();
                    }
                },
                null
            )
        );
    }

    private static Runnable dialogAction(final WorkspaceUiActions actions, final DatabaseType databaseType) {
        return new Runnable() {
            public void run() {
                actions.openConnectionDialog(databaseType);
            }
        };
    }

    private static String connectionLabel(WorkspaceDashboardRenderer.ConnectionSummary connection) {
        String marker = connection.active() ? "* " : "  ";
        String prodMarker = "PROD".equalsIgnoreCase(connection.environment()) ? "!! PROD !! " : "";
        return marker + prodMarker + "[" + connection.environment() + "] " + connection.name() + " [" + connection.databaseType() + "]";
    }

    public static String resultText(WorkspaceDashboardRenderer.DashboardState state) {
        return resultText(state, new TuiMessages(TuiLanguage.ENGLISH));
    }

    public static String resultText(WorkspaceDashboardRenderer.DashboardState state, TuiMessages messages) {
        if (!isBlank(state.lastError())) {
            return messages.localizeResultText(state.lastError());
        }
        return messages.localizeResultText(state.lastResult());
    }

    public static String statusText(WorkspaceDashboardRenderer.DashboardState state) {
        return new TuiMessages(TuiLanguage.ENGLISH).statusText(state);
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String valueOrDefault(String value, String fallback) {
        return isBlank(value) ? fallback : value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public final class WorkspaceComponents {

        private final BasicWindow window;
        private final Panel root;
        private final Panel navigationPanel;
        private final ActionListBox categoryList;
        private final ActionListBox actionPane;
        private List<NavigationCategory> navigation;
        private final TextBox sqlEditor;
        private final Panel resultsPanel;
        private final Label resultsText;
        private final Label statusText;
        private final Label helpText;
        private final Label titleText;
        private final Label editorTitle;
        private final Label resultsTitle;

        public WorkspaceComponents(
            BasicWindow window,
            Panel root,
            Panel navigationPanel,
            ActionListBox categoryList,
            ActionListBox actionPane,
            List<NavigationCategory> navigation,
            TextBox sqlEditor,
            Panel resultsPanel,
            Label resultsText,
            Label statusText,
            Label helpText,
            Label titleText,
            Label editorTitle,
            Label resultsTitle
        ) {
            this.window = window;
            this.root = root;
            this.navigationPanel = navigationPanel;
            this.categoryList = categoryList;
            this.actionPane = actionPane;
            this.navigation = navigation;
            this.sqlEditor = sqlEditor;
            this.resultsPanel = resultsPanel;
            this.resultsText = resultsText;
            this.statusText = statusText;
            this.helpText = helpText;
            this.titleText = titleText;
            this.editorTitle = editorTitle;
            this.resultsTitle = resultsTitle;
        }

        public BasicWindow window() {
            return window;
        }

        public Panel root() {
            return root;
        }

        public ActionListBox explorer() {
            return categoryList;
        }

        public Panel navigationPanel() {
            return navigationPanel;
        }

        public ActionListBox categoryList() {
            return categoryList;
        }

        public ActionListBox actionPane() {
            return actionPane;
        }

        public TextBox sqlEditor() {
            return sqlEditor;
        }

        public Panel resultsPanel() {
            return resultsPanel;
        }

        public Label resultsText() {
            return resultsText;
        }

        public Label statusText() {
            return statusText;
        }

        public Label helpText() {
            return helpText;
        }

        public Label titleText() {
            return titleText;
        }

        public void refresh(WorkspaceDashboardRenderer.DashboardState state) {
            window.setTitle(Gui2WorkspaceLayout.this.messages.windowTitle());
            resultsText.setText(Gui2WorkspaceLayout.resultText(state, Gui2WorkspaceLayout.this.messages));
            statusText.setText(Gui2WorkspaceLayout.this.messages.statusText(state));
            helpText.setText(Gui2WorkspaceLayout.this.messages.helpHint());
            titleText.setText(Gui2WorkspaceLayout.this.messages.windowTitle());
            editorTitle.setText(Gui2WorkspaceLayout.this.messages.sqlEditorTitle());
            resultsTitle.setText(Gui2WorkspaceLayout.this.messages.resultsLogsTitle());
        }

        public void rebuildExplorer(WorkspaceDashboardRenderer.DashboardState state, WorkspaceUiActions actions) {
            int selectedCategory = categoryList.getSelectedIndex();
            this.navigation = Gui2WorkspaceLayout.this.navigationFor(state, actions);
            Gui2WorkspaceLayout.this.populateNavigation(categoryList, actionPane, navigation);
            selectCategory(selectedCategory);
        }

        public void selectCategory(int index) {
            Gui2WorkspaceLayout.this.selectCategory(categoryList, actionPane, navigation, index);
        }

        public void refreshSelectedCategory() {
            Gui2WorkspaceLayout.this.refreshSelectedCategory(categoryList, actionPane, navigation);
        }

        public NavigationCategory selectedCategory() {
            int index = categoryList.getSelectedIndex();
            if (index < 0 || index >= navigation.size()) {
                return null;
            }
            return navigation.get(index);
        }

        public NavigationAction selectedAction() {
            NavigationCategory category = selectedCategory();
            if (category == null) {
                return null;
            }
            int index = actionPane.getSelectedIndex();
            if (index < 0 || index >= category.actions().size()) {
                return null;
            }
            return category.actions().get(index);
        }
    }

    enum CategoryKey {
        CONNECTIONS,
        NEW_CONNECTION,
        CONNECTION_ACTIONS,
        SQL_FILES,
        RESULTS_EXPORT,
        QUERY_LIBRARY,
        SETTINGS_HELP,
    }

    static final class NavigationCategory {

        private final CategoryKey key;
        private final String label;
        private final List<NavigationAction> actions;

        NavigationCategory(CategoryKey key, String label, List<NavigationAction> actions) {
            this.key = key;
            this.label = label;
            this.actions = actions == null ? Collections.<NavigationAction>emptyList() : actions;
        }

        CategoryKey key() {
            return key;
        }

        String label() {
            return label;
        }

        List<NavigationAction> actions() {
            return actions;
        }
    }

    static final class NavigationAction {

        private final String label;
        private final Runnable callback;
        private final Integer connectionIndex;

        NavigationAction(String label, Runnable callback, Integer connectionIndex) {
            this.label = label;
            this.callback = callback;
            this.connectionIndex = connectionIndex;
        }

        String label() {
            return label;
        }

        Runnable callback() {
            return callback;
        }

        Integer connectionIndex() {
            return connectionIndex;
        }
    }

    private static final class LayoutSize {

        private final int columns;
        private final int rows;
        private final int contentRows;
        private final int navigationRows;
        private final boolean compact;
        private final int editorRows;
        private final int resultsRows;

        private LayoutSize(TerminalSize terminalSize) {
            int terminalColumns = Math.max(1, terminalSize.getColumns());
            int terminalRows = Math.max(1, terminalSize.getRows());
            this.compact = terminalColumns < COMPACT_WIDTH || terminalRows < COMPACT_HEIGHT;
            this.columns = terminalColumns;
            this.rows = terminalRows;
            this.contentRows = Math.max(MIN_CONTENT_ROWS, terminalRows - CHROME_ROWS);
            this.navigationRows = compact ? 8 : 6;
            this.editorRows = compact ? Math.max(6, contentRows / 2) : Math.max(6, ((contentRows * 2) / 3) - 1);
            this.resultsRows = Math.max(3, contentRows - editorRows - 2);
        }

        public static LayoutSize from(TerminalSize terminalSize) {
            return new LayoutSize(terminalSize == null ? DEFAULT_TERMINAL_SIZE : terminalSize);
        }

        public TerminalSize rootSize() {
            return new TerminalSize(columns, rows);
        }

        public boolean compact() {
            return compact;
        }

        public TerminalSize navigationSize() {
            return new TerminalSize(columns, navigationRows);
        }

        public TerminalSize categorySize() {
            return compact ? new TerminalSize(columns, 4) : new TerminalSize(Math.max(24, (columns * 3) / 10), navigationRows);
        }

        public TerminalSize actionSize() {
            return compact
                ? new TerminalSize(columns, 4)
                : new TerminalSize(Math.max(20, columns - categorySize().getColumns()), navigationRows);
        }

        public TerminalSize editorSize() {
            return new TerminalSize(columns, editorRows);
        }

        public TerminalSize resultsSize() {
            return new TerminalSize(columns, resultsRows);
        }

        public TerminalSize resultsTextSize() {
            return new TerminalSize(columns, Math.max(1, resultsRows - 1));
        }

        public TerminalSize footerSize() {
            return new TerminalSize(columns, 1);
        }
    }

    public interface WorkspaceUiActions {
        void selectConnection(int index);

        void openConnectionDialog(DatabaseType databaseType);

        void switchLanguage();

        void openSqlFileDialog();

        void openSaveQueryDialog();

        void openQueryLibraryDialog();

        void openExportDialog(ExportScope scope);

        void editSelectedConnection();

        void testSelectedConnection();

        void deleteSelectedConnection();

        boolean handleWorkspaceKeyStroke(KeyStroke keyStroke);

        public static WorkspaceUiActions noop() {
            return new WorkspaceUiActions() {
                public void selectConnection(int index) {}

                public void openConnectionDialog(DatabaseType databaseType) {}

                public void switchLanguage() {}

                public void openSqlFileDialog() {}

                public void openSaveQueryDialog() {}

                public void openQueryLibraryDialog() {}

                public void openExportDialog(ExportScope scope) {}

                public void editSelectedConnection() {}

                public void testSelectedConnection() {}

                public void deleteSelectedConnection() {}

                public boolean handleWorkspaceKeyStroke(KeyStroke keyStroke) {
                    return false;
                }
            };
        }
    }

    private static final class ClampedActionListBox extends ActionListBox {

        public ClampedActionListBox(TerminalSize preferredSize) {
            super(preferredSize);
        }

        @Override
        public Interactable.Result handleKeyStroke(KeyStroke keyStroke) {
            Interactable.Result result = super.handleKeyStroke(keyStroke);
            if (keyStroke == null || getItemCount() == 0) {
                return result;
            }
            KeyType keyType = keyStroke.getKeyType();
            if (keyType == KeyType.ArrowDown && result == Interactable.Result.MOVE_FOCUS_DOWN) {
                setSelectedIndex(getItemCount() - 1);
                return Interactable.Result.HANDLED;
            }
            if (keyType == KeyType.ArrowUp && result == Interactable.Result.MOVE_FOCUS_UP) {
                setSelectedIndex(0);
                return Interactable.Result.HANDLED;
            }
            return result;
        }
    }
}
