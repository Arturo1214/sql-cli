package bo.ahosoft.sqlscript.tui;

import bo.ahosoft.sqlscript.cli.*;
import bo.ahosoft.sqlscript.config.*;
import bo.ahosoft.sqlscript.db.*;
import bo.ahosoft.sqlscript.domain.*;
import bo.ahosoft.sqlscript.sql.*;
import bo.ahosoft.sqlscript.template.*;
import bo.ahosoft.sqlscript.tui.*;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.gui2.BasicWindow;
import com.googlecode.lanterna.gui2.Button;
import com.googlecode.lanterna.gui2.ComboBox;
import com.googlecode.lanterna.gui2.Direction;
import com.googlecode.lanterna.gui2.GridLayout;
import com.googlecode.lanterna.gui2.Interactable;
import com.googlecode.lanterna.gui2.Label;
import com.googlecode.lanterna.gui2.LinearLayout;
import com.googlecode.lanterna.gui2.Panel;
import com.googlecode.lanterna.gui2.TextBox;
import com.googlecode.lanterna.gui2.TextGUI;
import com.googlecode.lanterna.gui2.Window;
import com.googlecode.lanterna.gui2.WindowBasedTextGUI;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Gui2WorkspaceController implements Gui2WorkspaceLayout.WorkspaceUiActions {

    private final InteractiveWorkspace.Session session;
    private final Gui2WorkspaceLayout layout;
    private Gui2WorkspaceLayout.WorkspaceComponents components;
    private Gui2ConnectionDialog.Form activeConnectionDialog;
    private BasicWindow activeConnectionDialogWindow;
    private BasicWindow activeHelpWindow;
    private boolean closeRequested;
    private FocusTarget focusTarget = FocusTarget.CATEGORY_MENU;
    private int resultScrollOffset;
    private int resultHorizontalOffset;
    private TuiLanguage language = TuiLanguage.ENGLISH;
    private String editorCleanSnapshot;
    private final SupportWorkflowFileService fileService = new SupportWorkflowFileService();
    private final CsvResultExporter csvExporter = new CsvResultExporter();

    public Gui2WorkspaceController(InteractiveWorkspace.Session session) {
        this(session, null);
    }

    public Gui2WorkspaceController(InteractiveWorkspace.Session session, Gui2WorkspaceLayout layout) {
        this.session = session;
        this.layout = layout == null ? new Gui2WorkspaceLayout(messages()) : layout;
    }

    public Gui2WorkspaceLayout.WorkspaceComponents build() {
        layout.setMessages(messages());
        components = layout.build(session.dashboardState(), this);
        editorCleanSnapshot = components.sqlEditor().getText();
        focus(FocusTarget.CATEGORY_MENU);
        return components;
    }

    public Gui2WorkspaceLayout.WorkspaceComponents build(TerminalSize terminalSize) {
        layout.setMessages(messages());
        components = layout.build(session.dashboardState(), this, terminalSize);
        editorCleanSnapshot = components.sqlEditor().getText();
        focus(FocusTarget.CATEGORY_MENU);
        return components;
    }

    public Gui2WorkspaceLayout.WorkspaceComponents components() {
        return components;
    }

    public boolean handleKeyStroke(KeyStroke keyStroke) {
        if (keyStroke == null) {
            return false;
        }
        if (keyStroke.getKeyType() == KeyType.Tab) {
            moveFocus(FocusDirection.NEXT);
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.ReverseTab || (keyStroke.isShiftDown() && keyStroke.getKeyType() == KeyType.Tab)) {
            moveFocus(FocusDirection.PREVIOUS);
            return true;
        }
        if (shouldHandleHelpShortcut(keyStroke)) {
            showHelp();
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.F2 || (keyStroke.isCtrlDown() && Character.valueOf('b').equals(lowerCharacter(keyStroke)))) {
            focus(FocusTarget.CATEGORY_MENU);
            return true;
        }
        if (
            keyStroke.getKeyType() == KeyType.F3 ||
            (keyStroke.isCtrlDown() &&
                (Character.valueOf('e').equals(lowerCharacter(keyStroke)) || Character.valueOf('l').equals(lowerCharacter(keyStroke))))
        ) {
            focus(FocusTarget.EDITOR);
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.F5 || (keyStroke.isCtrlDown() && Character.valueOf('r').equals(lowerCharacter(keyStroke)))) {
            runCurrentSql();
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.F6) {
            openSqlFileDialog();
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.F7) {
            openExportDialog(ExportScope.CURRENT_PAGE);
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.F8) {
            openExportDialog(ExportScope.ALL_PAGES);
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.F9) {
            openSaveQueryDialog();
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.F10) {
            openQueryLibraryDialog();
            return true;
        }
        if (focusTarget == FocusTarget.CATEGORY_MENU && isCategoryNavigation(keyStroke)) {
            Interactable.Result result = ensureBuilt().categoryList().handleInput(keyStroke);
            ensureBuilt().refreshSelectedCategory();
            return result != Interactable.Result.UNHANDLED;
        }
        if (focusTarget == FocusTarget.ACTION_PANE && isActionNavigation(keyStroke)) {
            Interactable.Result result = ensureBuilt().actionPane().handleInput(keyStroke);
            return result != Interactable.Result.UNHANDLED;
        }
        if (focusTarget == FocusTarget.CATEGORY_MENU && keyStroke.getKeyType() == KeyType.ArrowRight) {
            focus(FocusTarget.ACTION_PANE);
            return true;
        }
        if (focusTarget == FocusTarget.ACTION_PANE && keyStroke.getKeyType() == KeyType.ArrowLeft) {
            focus(FocusTarget.CATEGORY_MENU);
            return true;
        }
        if (focusTarget == FocusTarget.EDITOR && isEditorTextInput(keyStroke)) {
            return handleEditorTextInput(keyStroke);
        }
        if (focusTarget == FocusTarget.RESULTS && keyStroke.getKeyType() == KeyType.ArrowDown) {
            scrollResults(1);
            return true;
        }
        if (focusTarget == FocusTarget.RESULTS && keyStroke.getKeyType() == KeyType.ArrowUp) {
            scrollResults(-1);
            return true;
        }
        if (focusTarget == FocusTarget.RESULTS && keyStroke.getKeyType() == KeyType.ArrowRight) {
            scrollResultsHorizontally(resultsViewportColumns(ensureBuilt()));
            return true;
        }
        if (focusTarget == FocusTarget.RESULTS && keyStroke.getKeyType() == KeyType.ArrowLeft) {
            scrollResultsHorizontally(-resultsViewportColumns(ensureBuilt()));
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.PageDown) {
            nextResultPage();
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.PageUp) {
            previousResultPage();
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.Escape) {
            requestClose();
            return true;
        }
        if (keyStroke.getKeyType() == KeyType.Enter) {
            handleEnter();
            return true;
        }
        return false;
    }

    public void handleEnter() {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        if (focusTarget == FocusTarget.CATEGORY_MENU) {
            Gui2WorkspaceLayout.NavigationCategory category = current.selectedCategory();
            if (category != null && category.actions().size() == 1) {
                current.actionPane().runSelectedItem();
                return;
            }
            focus(FocusTarget.ACTION_PANE);
            return;
        }
        Gui2WorkspaceLayout.NavigationAction action = current.selectedAction();
        current.actionPane().runSelectedItem();
        if (action != null && action.connectionIndex() != null) {
            focus(FocusTarget.EDITOR);
        }
    }

    public void selectConnection(int index) {
        session.selectConnectionAt(index);
        ensureBuilt().rebuildExplorer(session.dashboardState(), this);
        refresh();
    }

    public void openConnectionDialog(DatabaseType databaseType) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        activeConnectionDialog = new Gui2ConnectionDialog(session, messages()).open(databaseType);
        activeConnectionDialogWindow = connectionDialogWindow(activeConnectionDialog);
        WindowBasedTextGUI textGUI = current.window().getTextGUI();
        if (textGUI != null) {
            textGUI.addWindow(activeConnectionDialogWindow);
        }
        current.resultsText().setText(activeConnectionDialog.feedback());
    }

    public void editSelectedConnection() {
        String name = selectedConnectionName();
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        if (name == null) {
            current.resultsText().setText(messages().noConnectionSelected());
            return;
        }
        ConnectionConfig existing = session.connectionNamed(name);
        if (existing == null) {
            current.resultsText().setText(messages().noConnectionSelected());
            return;
        }
        activeConnectionDialog = new Gui2ConnectionDialog(session, messages()).openEdit(name, existing);
        activeConnectionDialogWindow = connectionDialogWindow(activeConnectionDialog);
        WindowBasedTextGUI textGUI = current.window().getTextGUI();
        if (textGUI != null) {
            textGUI.addWindow(activeConnectionDialogWindow);
        }
        current.resultsText().setText(activeConnectionDialog.feedback());
    }

    public void testSelectedConnection() {
        testSelectedConnection(5000L);
    }

    public boolean testSelectedConnection(long timeoutMillis) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        String name = selectedConnectionName();
        ConnectionConfig config = session.connectionNamed(name);
        if (config == null) {
            current.resultsText().setText(messages().noConnectionSelected());
            return false;
        }
        ConnectionTestResult result = session.testConnectionFromAction(config, timeoutMillis);
        current.resultsText().setText(result.message());
        refresh();
        current.resultsText().setText(result.message());
        return result.successful();
    }

    public void deleteSelectedConnection() {
        deleteSelectedConnection(false);
    }

    public boolean deleteSelectedConnection(boolean confirmed) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        String name = selectedConnectionName();
        if (name == null || session.connectionNamed(name) == null) {
            current.resultsText().setText(messages().noConnectionSelected());
            return false;
        }
        if (!confirmed) {
            current.resultsText().setText(messages().deleteConnectionConfirmation(name));
            showDeleteConnectionConfirmation(name);
            return false;
        }
        try {
            boolean deleted = session.deleteConnectionFromAction(name);
            current.rebuildExplorer(session.dashboardState(), this);
            refresh();
            return deleted;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public void switchLanguage() {
        language = language.toggle();
        layout.setMessages(messages());
        ensureBuilt().rebuildExplorer(session.dashboardState(), this);
        refresh();
    }

    public void openSqlFileDialog() {
        final TextBox path = new TextBox(new TerminalSize(60, 1));
        BasicWindow window = pathDialog(
            messages().openSqlFileTitle(),
            path,
            new DialogAction() {
                public boolean run(BasicWindow dialog) {
                    return openSqlFile(path.getText(), false);
                }
            }
        );
        addOrRenderWindow(window, messages().openSqlFileTitle());
    }

    public void openExportDialog(final ExportScope scope) {
        final TextBox path = new TextBox(new TerminalSize(60, 1));
        BasicWindow window = pathDialog(
            messages().exportTitle(scope),
            path,
            new DialogAction() {
                public boolean run(BasicWindow dialog) {
                    return beginExportFromDialog(path.getText(), scope, dialog);
                }
            }
        );
        addOrRenderWindow(window, messages().exportTitle(scope));
    }

    public void openSaveQueryDialog() {
        final TextBox name = new TextBox(new TerminalSize(42, 1));
        final TextBox description = new TextBox(new TerminalSize(42, 1));
        final TextBox tags = new TextBox(new TerminalSize(42, 1));
        final TextBox favorite = new TextBox(new TerminalSize(8, 1));
        final BasicWindow[] dialog = new BasicWindow[1];
        Panel fields = new Panel(new GridLayout(2));
        fields.addComponent(new Label(messages().name()));
        fields.addComponent(name);
        fields.addComponent(new Label(messages().description()));
        fields.addComponent(description);
        fields.addComponent(new Label(messages().tags()));
        fields.addComponent(tags);
        fields.addComponent(new Label(messages().favorite()));
        fields.addComponent(favorite);
        Panel buttons = new Panel(new LinearLayout(Direction.HORIZONTAL));
        buttons.addComponent(
            new Button(
                messages().save(),
                new Runnable() {
                    public void run() {
                        if (
                            saveCurrentQueryToLibrary(
                                name.getText(),
                                description.getText(),
                                tags.getText(),
                                isTruthy(favorite.getText()),
                                false
                            )
                        ) {
                            closeDialog(dialog[0]);
                        }
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().saveTemplate(),
                new Runnable() {
                    public void run() {
                        if (
                            saveCurrentQueryTemplateToLibrary(
                                name.getText(),
                                description.getText(),
                                tags.getText(),
                                isTruthy(favorite.getText()),
                                false
                            )
                        ) {
                            closeDialog(dialog[0]);
                        }
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().cancel(),
                new Runnable() {
                    public void run() {
                        closeDialog(dialog[0]);
                    }
                }
            )
        );
        Panel root = new Panel(new LinearLayout(Direction.VERTICAL));
        root.addComponent(new Label(QueryLibraryStore.PRIVACY_WARNING));
        root.addComponent(fields);
        root.addComponent(buttons);
        BasicWindow window = new BasicWindow(messages().saveQueryTitle());
        dialog[0] = window;
        window.setHints(Arrays.asList(Window.Hint.CENTERED, Window.Hint.MODAL));
        window.setComponent(root);
        addOrRenderWindow(window, messages().saveQueryTitle());
    }

    public void openQueryLibraryDialog() {
        final TextBox search = new TextBox(new TerminalSize(42, 1));
        final TextBox id = new TextBox(new TerminalSize(42, 1));
        final BasicWindow[] dialog = new BasicWindow[1];
        Panel root = new Panel(new LinearLayout(Direction.VERTICAL));
        root.addComponent(new Label(renderQueryLibraryEntries(safeListQueryLibrary())));
        Panel fields = new Panel(new GridLayout(2));
        fields.addComponent(new Label(messages().search()));
        fields.addComponent(search);
        fields.addComponent(new Label("ID"));
        fields.addComponent(id);
        root.addComponent(fields);
        Panel buttons = new Panel(new LinearLayout(Direction.HORIZONTAL));
        buttons.addComponent(
            new Button(
                messages().search(),
                new Runnable() {
                    public void run() {
                        searchQueryLibrary(search.getText());
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().load(),
                new Runnable() {
                    public void run() {
                        loadQueryFromLibrary(id.getText(), false);
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().fillTemplate(),
                new Runnable() {
                    public void run() {
                        openTemplateFillDialog(id.getText());
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().delete(),
                new Runnable() {
                    public void run() {
                        deleteQueryFromLibrary(id.getText(), false);
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().favorite(),
                new Runnable() {
                    public void run() {
                        setQueryLibraryFavorite(id.getText(), true);
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().unfavorite(),
                new Runnable() {
                    public void run() {
                        setQueryLibraryFavorite(id.getText(), false);
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().close(),
                new Runnable() {
                    public void run() {
                        closeDialog(dialog[0]);
                    }
                }
            )
        );
        root.addComponent(buttons);
        BasicWindow window = new BasicWindow(messages().queryLibraryTitle());
        dialog[0] = window;
        window.setHints(Arrays.asList(Window.Hint.CENTERED, Window.Hint.MODAL));
        window.setComponent(root);
        addOrRenderWindow(window, messages().queryLibraryTitle());
    }

    public boolean saveCurrentQueryToLibrary(String name, String description, String tags, boolean favorite, boolean overwrite) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        try {
            QueryLibraryEntry entry = session.saveQueryLibraryEntry(
                name,
                current.sqlEditor().getText(),
                description,
                splitCsv(tags),
                favorite,
                overwrite
            );
            current.resultsText().setText("Saved query: " + entry.id() + System.lineSeparator() + QueryLibraryStore.PRIVACY_WARNING);
            session.replaceBuffer(current.sqlEditor().getText());
            editorCleanSnapshot = current.sqlEditor().getText();
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public boolean saveCurrentQueryTemplateToLibrary(String name, String description, String tags, boolean favorite, boolean overwrite) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        try {
            String sql = current.sqlEditor().getText();
            QueryTemplate template = QueryTemplateParser.parse(sql);
            QueryLibraryEntry entry = session.saveTemplateQueryLibraryEntry(
                name,
                sql,
                description,
                splitCsv(tags),
                favorite,
                parameterNames(template),
                overwrite
            );
            current.resultsText().setText("Saved template: " + entry.id() + System.lineSeparator() + messages().rawSubstitutionWarning());
            session.replaceBuffer(sql);
            editorCleanSnapshot = sql;
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public boolean searchQueryLibrary(String text) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        try {
            current.resultsText().setText(renderQueryLibraryEntries(session.searchQueryLibraryEntries(text)));
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public boolean loadQueryFromLibrary(String id, boolean replaceDirty) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        try {
            QueryLibraryEntry entry = session.loadQueryLibraryEntry(id);
            if (isDirty(current) && !replaceDirty) {
                current.resultsText().setText(messages().replaceDirtyEditorConfirmation());
                return false;
            }
            current.sqlEditor().setText(entry.sql());
            current.sqlEditor().setCaretPosition(0, 0);
            session.replaceBuffer(entry.sql());
            editorCleanSnapshot = entry.sql();
            current.resultsText().setText("Loaded query into editor: " + entry.id());
            refreshEditorDiagnostics(current);
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public boolean openTemplateFillDialog(String id) {
        final Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        final QueryLibraryEntry entry;
        try {
            entry = session.loadQueryLibraryEntry(id);
            if (!entry.template()) {
                current.resultsText().setText("Query is not a template: " + entry.id());
                return false;
            }
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
        final List<String> parameterNames = entry.templateParameters().isEmpty()
            ? parameterNames(QueryTemplateParser.parse(entry.sql()))
            : entry.templateParameters();
        final List<TextBox> fields = new ArrayList<TextBox>();
        final BasicWindow[] dialog = new BasicWindow[1];
        Panel root = new Panel(new LinearLayout(Direction.VERTICAL));
        root.addComponent(new Label(messages().rawSubstitutionWarning()));
        Panel inputs = new Panel(new GridLayout(2));
        for (String parameterName : parameterNames) {
            TextBox field = new TextBox(new TerminalSize(42, 1));
            inputs.addComponent(new Label(parameterName));
            inputs.addComponent(field);
            fields.add(field);
        }
        root.addComponent(inputs);
        Panel buttons = new Panel(new LinearLayout(Direction.HORIZONTAL));
        buttons.addComponent(
            new Button(
                messages().preview(),
                new Runnable() {
                    public void run() {
                        previewTemplateFromLibrary(entry.id(), collectTemplateValues(parameterNames, fields));
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().load(),
                new Runnable() {
                    public void run() {
                        if (fillTemplateFromLibrary(entry.id(), collectTemplateValues(parameterNames, fields), false)) {
                            closeDialog(dialog[0]);
                        }
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().cancel(),
                new Runnable() {
                    public void run() {
                        closeDialog(dialog[0]);
                    }
                }
            )
        );
        root.addComponent(buttons);
        BasicWindow window = new BasicWindow(messages().templateFillTitle());
        dialog[0] = window;
        window.setHints(Arrays.asList(Window.Hint.CENTERED, Window.Hint.MODAL));
        window.setComponent(root);
        addOrRenderWindow(window, messages().templateFillTitle());
        return true;
    }

    public boolean previewTemplateFromLibrary(String id, List<String> values) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        try {
            QueryLibraryEntry entry = session.loadQueryLibraryEntry(id);
            RenderedQueryTemplate rendered = renderTemplate(entry, values);
            current.resultsText().setText(messages().rawSubstitutionWarning() + System.lineSeparator() + rendered.sql());
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public boolean fillTemplateFromLibrary(String id, List<String> values, boolean replaceDirty) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        try {
            QueryLibraryEntry entry = session.loadQueryLibraryEntry(id);
            RenderedQueryTemplate rendered = renderTemplate(entry, values);
            if (isDirty(current) && !replaceDirty) {
                current.resultsText().setText(messages().replaceDirtyEditorConfirmation());
                return false;
            }
            current.sqlEditor().setText(rendered.sql());
            current.sqlEditor().setCaretPosition(0, 0);
            session.replaceBuffer(rendered.sql());
            editorCleanSnapshot = rendered.sql();
            current
                .resultsText()
                .setText(
                    "Rendered template loaded into editor: " + entry.id() + System.lineSeparator() + messages().rawSubstitutionWarning()
                );
            refreshEditorDiagnostics(current);
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public boolean deleteQueryFromLibrary(String id, boolean confirmed) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        try {
            String slug = QueryLibraryStore.slug(id);
            if (!confirmed) {
                current.resultsText().setText("Delete saved query: " + slug + "?");
                return false;
            }
            current.resultsText().setText(session.deleteQueryLibraryEntry(slug) ? "Deleted query: " + slug : "Query not found: " + slug);
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public boolean setQueryLibraryFavorite(String id, boolean favorite) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        try {
            QueryLibraryEntry entry = session.setQueryLibraryFavorite(id, favorite);
            current.resultsText().setText("Updated favorite: " + entry.id() + " = " + favorite);
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    private boolean beginExportFromDialog(String typedPath, ExportScope scope, BasicWindow pathDialog) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        File target;
        try {
            target = fileService.validateExportTarget(typedPath, true);
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
        if (scope == ExportScope.ALL_PAGES) {
            current.resultsText().setText(messages().exportAllPagesConfirmation());
            showAllPagesConfirmation(pathDialog, target);
            return false;
        }
        if (target.exists()) {
            current.resultsText().setText(messages().overwriteConfirmation(target.getPath()));
            showOverwriteConfirmation(pathDialog, target, scope, true);
            return false;
        }
        return exportResults(target.getPath(), scope, false, true);
    }

    public boolean openSqlFile(String typedPath, boolean replaceDirty) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        if (isDirty(current) && !replaceDirty) {
            current.resultsText().setText(messages().replaceDirtyEditorConfirmation());
            return false;
        }
        try {
            SupportWorkflowFileService.LoadedSqlFile loaded = fileService.readSqlFile(typedPath);
            current.sqlEditor().setText(loaded.content());
            current.sqlEditor().setCaretPosition(0, 0);
            editorCleanSnapshot = loaded.content();
            session.replaceBuffer(loaded.content());
            current.resultsText().setText(messages().sqlFileLoaded(loaded.file().getCanonicalPath()));
            refreshEditorDiagnostics(current);
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public boolean exportResults(String typedPath, ExportScope scope, boolean overwrite, boolean confirmAllPages) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        if (scope == ExportScope.ALL_PAGES && !confirmAllPages) {
            current.resultsText().setText(messages().exportAllPagesCancelled());
            return false;
        }
        try {
            File target = fileService.validateExportTarget(typedPath, overwrite);
            csvExporter.export(session.lastExecutionResult(), target, scope, overwrite);
            current.resultsText().setText(messages().csvExported(target.getCanonicalPath()));
            return true;
        } catch (Exception ex) {
            current.resultsText().setText(ex.getMessage());
            return false;
        }
    }

    public boolean handleWorkspaceKeyStroke(KeyStroke keyStroke) {
        if (keyStroke == null) {
            return false;
        }
        KeyType keyType = keyStroke.getKeyType();
        if (keyType == KeyType.Enter) {
            Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
            if (
                focusTarget == FocusTarget.CATEGORY_MENU ||
                focusTarget == FocusTarget.ACTION_PANE ||
                current.categoryList().isFocused() ||
                current.actionPane().isFocused()
            ) {
                return handleKeyStroke(keyStroke);
            }
            return false;
        }
        if (shouldHandleHelpShortcut(keyStroke)) {
            return handleKeyStroke(keyStroke);
        }
        if (isWorkspaceShortcut(keyStroke)) {
            return handleKeyStroke(keyStroke);
        }
        return false;
    }

    private boolean handleEditorTextInput(KeyStroke keyStroke) {
        Interactable.Result result = ensureBuilt().sqlEditor().handleInput(keyStroke);
        return result != Interactable.Result.UNHANDLED;
    }

    public Gui2ConnectionDialog.Form activeConnectionDialog() {
        return activeConnectionDialog;
    }

    public Gui2ConnectionDialog.Result cancelActiveConnectionDialog() {
        Gui2ConnectionDialog.Form dialog = activeConnectionDialog;
        if (dialog == null) {
            dialog = new Gui2ConnectionDialog(session, messages()).open(DatabaseType.ORACLE);
        }
        Gui2ConnectionDialog.Result result = dialog.cancel();
        activeConnectionDialog = null;
        closeActiveConnectionDialogWindow();
        ensureBuilt().resultsText().setText(result.message());
        return result;
    }

    public Gui2ConnectionDialog.Result submitConnection(Gui2ConnectionDialog.Request request) {
        Gui2ConnectionDialog.Result result = new Gui2ConnectionDialog(session, messages()).submit(request);
        if (result.created()) {
            Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
            WorkspaceDashboardRenderer.DashboardState state = session.dashboardState();
            current.rebuildExplorer(state, this);
            current.refresh(state);
        }
        return result;
    }

    private BasicWindow connectionDialogWindow(final Gui2ConnectionDialog.Form form) {
        final TextBox name = new TextBox(new TerminalSize(42, 1), valueOrEmpty(form.name()));
        final ComboBox<ConnectionEnvironment> environment = new ComboBox<ConnectionEnvironment>(
            Arrays.asList(ConnectionEnvironment.values())
        );
        environment.setReadOnly(true);
        environment.setSelectedItem(form.environment());
        final TextBox jdbcUrl = new TextBox(new TerminalSize(42, 1), valueOrDefault(form.jdbcUrl(), defaultJdbcUrl(form.databaseType())));
        final TextBox username = new TextBox(new TerminalSize(42, 1), valueOrEmpty(form.username()));
        final TextBox password = new TextBox(new TerminalSize(42, 1)).setMask('*');
        final TextBox schemas = new TextBox(new TerminalSize(42, 1), joinComma(form.selectedSchemas()));

        Panel fields = new Panel(new GridLayout(2));
        final TuiMessages messages = messages();
        fields.addComponent(new Label(messages.name()));
        fields.addComponent(name);
        fields.addComponent(new Label(messages.environment()));
        fields.addComponent(environment);
        fields.addComponent(new Label(messages.jdbcUrl()));
        fields.addComponent(jdbcUrl);
        fields.addComponent(new Label(messages.username()));
        fields.addComponent(username);
        fields.addComponent(new Label(messages.password()));
        fields.addComponent(password);
        fields.addComponent(new Label(messages.schemas()));
        fields.addComponent(schemas);
        if (form.mode() == Gui2ConnectionDialog.Mode.EDIT) {
            fields.addComponent(new Label(""));
            fields.addComponent(new Label(messages.keepExistingPasswordHint()));
        }

        Panel buttons = new Panel(new LinearLayout(Direction.HORIZONTAL));
        buttons.addComponent(
            new Button(
                messages.save(),
                new Runnable() {
                    public void run() {
                        Gui2ConnectionDialog.Request request = requestFromFields(
                            form,
                            environment,
                            name,
                            jdbcUrl,
                            username,
                            password,
                            schemas
                        );
                        Gui2ConnectionDialog.Result result = submitConnection(request);
                        ensureBuilt().resultsText().setText(result.message());
                        if (result.created()) {
                            activeConnectionDialog = null;
                            closeActiveConnectionDialogWindow();
                        }
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages.testConnection(),
                new Runnable() {
                    public void run() {
                        Gui2ConnectionDialog.Result result = new Gui2ConnectionDialog(session, messages()).test(
                            requestFromFields(form, environment, name, jdbcUrl, username, password, schemas),
                            5000L
                        );
                        ensureBuilt().resultsText().setText(result.message());
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages.cancel(),
                new Runnable() {
                    public void run() {
                        cancelActiveConnectionDialog();
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages.back(),
                new Runnable() {
                    public void run() {
                        cancelActiveConnectionDialog();
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages.defaults(),
                new Runnable() {
                    public void run() {
                        jdbcUrl.setText(defaultJdbcUrl(form.databaseType()));
                        environment.setSelectedItem(ConnectionEnvironment.DEV);
                        schemas.setText(defaultSchemas(form.databaseType()));
                    }
                }
            )
        );

        Panel root = new Panel(new LinearLayout(Direction.VERTICAL));
        root.addComponent(new Label(form.feedback()));
        root.addComponent(fields);
        root.addComponent(buttons);

        BasicWindow window = new BasicWindow(
            form.mode() == Gui2ConnectionDialog.Mode.EDIT
                ? messages.editConnectionWindowTitle(form.databaseType())
                : messages.connectionWindowTitle(form.databaseType())
        );
        window.setHints(Arrays.asList(Window.Hint.CENTERED, Window.Hint.MODAL));
        window.setComponent(root);
        return window;
    }

    private BasicWindow pathDialog(String title, final TextBox path, final DialogAction action) {
        final BasicWindow[] dialog = new BasicWindow[1];
        Panel root = new Panel(new LinearLayout(Direction.VERTICAL));
        root.addComponent(new Label(messages().pathLabel()));
        root.addComponent(path);
        Panel buttons = new Panel(new LinearLayout(Direction.HORIZONTAL));
        buttons.addComponent(
            new Button(
                messages().save(),
                new Runnable() {
                    public void run() {
                        if (action.run(dialog[0])) {
                            closeDialog(dialog[0]);
                        }
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().cancel(),
                new Runnable() {
                    public void run() {
                        closeDialog(dialog[0]);
                    }
                }
            )
        );
        root.addComponent(buttons);
        BasicWindow window = new BasicWindow(title);
        dialog[0] = window;
        window.setHints(Arrays.asList(Window.Hint.CENTERED, Window.Hint.MODAL));
        window.setComponent(root);
        return window;
    }

    private Gui2ConnectionDialog.Request requestFromFields(
        Gui2ConnectionDialog.Form form,
        ComboBox<ConnectionEnvironment> environment,
        TextBox name,
        TextBox jdbcUrl,
        TextBox username,
        TextBox password,
        TextBox schemas
    ) {
        List<String> selectedSchemas = splitSchemas(schemas.getText());
        Gui2ConnectionDialog.PasswordDraft passwordDraft = form.mode() == Gui2ConnectionDialog.Mode.EDIT && isBlank(password.getText())
            ? Gui2ConnectionDialog.PasswordDraft.preserveExisting()
            : Gui2ConnectionDialog.PasswordDraft.replaceWith(password.getText());
        return new Gui2ConnectionDialog.Request(
            form.mode(),
            form.mode() == Gui2ConnectionDialog.Mode.EDIT ? selectedConnectionName() : null,
            form.databaseType(),
            environment.getSelectedItem(),
            name.getText(),
            jdbcUrl.getText(),
            username.getText(),
            passwordDraft,
            form.mode() == Gui2ConnectionDialog.Mode.EDIT ? existingPasswordForSelectedConnection() : null,
            selectedSchemas,
            selectedSchemas
        );
    }

    private String existingPasswordForSelectedConnection() {
        ConnectionConfig config = session.connectionNamed(selectedConnectionName());
        return config == null ? null : config.password();
    }

    private void showDeleteConnectionConfirmation(final String name) {
        final BasicWindow[] dialog = new BasicWindow[1];
        Panel root = confirmationRoot(messages().deleteConnectionConfirmation(name));
        Panel buttons = new Panel(new LinearLayout(Direction.HORIZONTAL));
        buttons.addComponent(
            new Button(
                messages().delete(),
                new Runnable() {
                    public void run() {
                        if (deleteSelectedConnection(true)) {
                            closeDialog(dialog[0]);
                        }
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().cancel(),
                new Runnable() {
                    public void run() {
                        closeDialog(dialog[0]);
                    }
                }
            )
        );
        root.addComponent(buttons);
        dialog[0] = confirmationWindow(messages().deleteConnectionTitle(), root);
        addOrRenderWindow(dialog[0], messages().deleteConnectionConfirmation(name));
    }

    private interface DialogAction {
        boolean run(BasicWindow dialog);
    }

    private void showAllPagesConfirmation(final BasicWindow pathDialog, final File target) {
        final BasicWindow[] confirmDialog = new BasicWindow[1];
        Panel root = confirmationRoot(messages().exportAllPagesConfirmation());
        Panel buttons = new Panel(new LinearLayout(Direction.HORIZONTAL));
        buttons.addComponent(
            new Button(
                messages().continueAction(),
                new Runnable() {
                    public void run() {
                        if (target.exists()) {
                            ensureBuilt().resultsText().setText(messages().overwriteConfirmation(target.getPath()));
                            showOverwriteConfirmation(pathDialog, target, ExportScope.ALL_PAGES, true);
                            closeDialog(confirmDialog[0]);
                            return;
                        }
                        if (exportResults(target.getPath(), ExportScope.ALL_PAGES, false, true)) {
                            closeDialog(confirmDialog[0]);
                            closeDialog(pathDialog);
                        }
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().cancel(),
                new Runnable() {
                    public void run() {
                        ensureBuilt().resultsText().setText(messages().exportAllPagesCancelled());
                        closeDialog(confirmDialog[0]);
                        closeDialog(pathDialog);
                    }
                }
            )
        );
        root.addComponent(buttons);
        confirmDialog[0] = confirmationWindow(messages().exportAllPagesConfirmationTitle(), root);
        addOrRenderWindow(confirmDialog[0], messages().exportAllPagesConfirmation());
    }

    private void showOverwriteConfirmation(
        final BasicWindow pathDialog,
        final File target,
        final ExportScope scope,
        final boolean allPagesConfirmed
    ) {
        final BasicWindow[] confirmDialog = new BasicWindow[1];
        Panel root = confirmationRoot(messages().overwriteConfirmation(target.getPath()));
        Panel buttons = new Panel(new LinearLayout(Direction.HORIZONTAL));
        buttons.addComponent(
            new Button(
                messages().overwriteAction(),
                new Runnable() {
                    public void run() {
                        if (exportResults(target.getPath(), scope, true, allPagesConfirmed)) {
                            closeDialog(confirmDialog[0]);
                            closeDialog(pathDialog);
                        }
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().cancel(),
                new Runnable() {
                    public void run() {
                        ensureBuilt().resultsText().setText(messages().exportOverwriteCancelled());
                        closeDialog(confirmDialog[0]);
                        closeDialog(pathDialog);
                    }
                }
            )
        );
        root.addComponent(buttons);
        confirmDialog[0] = confirmationWindow(messages().overwriteConfirmationTitle(), root);
        addOrRenderWindow(confirmDialog[0], messages().overwriteConfirmation(target.getPath()));
    }

    private Panel confirmationRoot(String message) {
        Panel root = new Panel(new LinearLayout(Direction.VERTICAL));
        root.addComponent(new Label(message));
        return root;
    }

    private BasicWindow confirmationWindow(String title, Panel root) {
        BasicWindow window = new BasicWindow(title);
        window.setHints(Arrays.asList(Window.Hint.CENTERED, Window.Hint.MODAL));
        window.setComponent(root);
        return window;
    }

    private static void closeDialog(BasicWindow window) {
        if (window == null) {
            return;
        }
        TextGUI textGUI = window.getTextGUI();
        if (textGUI instanceof WindowBasedTextGUI) {
            ((WindowBasedTextGUI) textGUI).removeWindow(window);
        }
        window.close();
    }

    private void addOrRenderWindow(BasicWindow window, String fallback) {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        WindowBasedTextGUI textGUI = current.window().getTextGUI();
        if (textGUI != null) {
            textGUI.addWindow(window);
        } else {
            current.resultsText().setText(fallback);
        }
    }

    private void closeActiveConnectionDialogWindow() {
        if (activeConnectionDialogWindow != null) {
            activeConnectionDialogWindow.close();
            activeConnectionDialogWindow = null;
        }
    }

    private static List<String> splitSchemas(String value) {
        List<String> schemas = new ArrayList<String>();
        if (value == null || value.trim().isEmpty()) {
            return schemas;
        }
        for (String token : value.split(",")) {
            String schema = token.trim();
            if (!schema.isEmpty()) {
                schemas.add(schema);
            }
        }
        return schemas;
    }

    private String selectedConnectionName() {
        WorkspaceDashboardRenderer.DashboardState state = session.dashboardState();
        Gui2WorkspaceLayout.WorkspaceComponents current = components;
        Gui2WorkspaceLayout.NavigationAction action = current == null ? null : current.selectedAction();
        if (action != null && action.connectionIndex() != null) {
            int selectedIndex = action.connectionIndex().intValue();
            if (selectedIndex >= 0 && selectedIndex < state.connections().size()) {
                return state.connections().get(selectedIndex).name();
            }
        }
        return session.activeConnectionName();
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

    private static List<String> splitCsv(String value) {
        List<String> values = new ArrayList<String>();
        if (value == null || value.trim().isEmpty()) {
            return values;
        }
        for (String token : value.split(",")) {
            String trimmed = token.trim();
            if (!trimmed.isEmpty()) {
                values.add(trimmed);
            }
        }
        return values;
    }

    private static List<String> parameterNames(QueryTemplate template) {
        List<String> names = new ArrayList<String>();
        for (TemplateParameter parameter : template.parameters()) {
            names.add(parameter.name());
        }
        return names;
    }

    private static List<String> collectTemplateValues(List<String> parameterNames, List<TextBox> fields) {
        List<String> values = new ArrayList<String>();
        for (int i = 0; i < parameterNames.size(); i++) {
            values.add(i < fields.size() ? fields.get(i).getText() : "");
        }
        return values;
    }

    private static RenderedQueryTemplate renderTemplate(QueryLibraryEntry entry, List<String> values) {
        if (!entry.template()) {
            throw new IllegalArgumentException("Query is not a template: " + entry.id());
        }
        List<String> names = entry.templateParameters().isEmpty()
            ? parameterNames(QueryTemplateParser.parse(entry.sql()))
            : entry.templateParameters();
        if (values == null || values.size() < names.size()) {
            throw new IllegalArgumentException("Missing value for template parameter: " + names.get(values == null ? 0 : values.size()));
        }
        Map<String, String> mapped = new LinkedHashMap<String, String>();
        for (int i = 0; i < names.size(); i++) {
            mapped.put(names.get(i), values.get(i));
        }
        return QueryTemplateRenderer.render(QueryTemplateParser.parse(entry.sql()), mapped);
    }

    private static boolean isTruthy(String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        return "true".equals(normalized) || "yes".equals(normalized) || "y".equals(normalized) || "1".equals(normalized);
    }

    private List<QueryLibraryEntry> safeListQueryLibrary() {
        try {
            return session.listQueryLibraryEntries();
        } catch (Exception ex) {
            ensureBuilt().resultsText().setText(ex.getMessage());
            return new ArrayList<QueryLibraryEntry>();
        }
    }

    private static String renderQueryLibraryEntries(List<QueryLibraryEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return "No saved queries";
        }
        StringBuilder rendered = new StringBuilder();
        for (QueryLibraryEntry entry : entries) {
            if (rendered.length() > 0) {
                rendered.append(System.lineSeparator());
            }
            rendered.append(entry.favorite() ? "* " : "  ");
            rendered.append(entry.id()).append(" | ").append(entry.name()).append(" | ");
            rendered.append(joinComma(entry.tags())).append(" | ").append(entry.description());
        }
        return rendered.toString();
    }

    private static String joinComma(List<String> values) {
        StringBuilder joined = new StringBuilder();
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (joined.length() > 0) {
                joined.append(", ");
            }
            joined.append(value);
        }
        return joined.toString();
    }

    private static String defaultJdbcUrl(DatabaseType databaseType) {
        if (databaseType == DatabaseType.POSTGRESQL) {
            return "jdbc:postgresql://localhost:5432/postgres";
        }
        return "jdbc:oracle:thin:@localhost:1521/XEPDB1";
    }

    private static String defaultSchemas(DatabaseType databaseType) {
        if (databaseType == DatabaseType.POSTGRESQL) {
            return "public";
        }
        return "";
    }

    public void runCurrentSql() {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        String editorText = current.sqlEditor().getText();
        int cursorOffset = caretOffset(current);
        if (editorText == null || editorText.trim().isEmpty()) {
            session.runCurrentBuffer(editorText, cursorOffset);
            resultScrollOffset = 0;
            resultHorizontalOffset = 0;
            refresh();
            return;
        }
        String statement = SqlStatementSelector.currentStatement(editorText == null ? "" : editorText, cursorOffset);
        ConnectionConfig activeConnection = session.activeConnection();
        WorkspaceCommand editorCommand = WorkspaceCommand.parse(statement);
        if (activeConnection != null && !isEditorMetadata(editorCommand.type()) && SafetyGuard.isDestructive(statement)) {
            try {
                MutationWhereValidator.requireTopLevelWhereForMutations(statement);
            } catch (IllegalArgumentException ex) {
                session.runCurrentBuffer(editorText, cursorOffset);
                resultScrollOffset = 0;
                resultHorizontalOffset = 0;
                refresh();
                return;
            }
            showDangerousSqlConfirmation(editorText, cursorOffset, statement, activeConnection);
            return;
        }
        session.runCurrentBuffer(editorText, cursorOffset);
        resultScrollOffset = 0;
        resultHorizontalOffset = 0;
        refresh();
    }

    private void showDangerousSqlConfirmation(
        final String editorText,
        final int cursorOffset,
        String statement,
        ConnectionConfig activeConnection
    ) {
        final boolean production = activeConnection.environment().isProduction();
        final String requiredConfirmation = SafetyGuard.requiredConfirmation(
            activeConnection.environment(),
            session.activeConnectionName()
        );
        final TextBox confirmation = new TextBox(new TerminalSize(42, 1));
        final BasicWindow[] dialog = new BasicWindow[1];
        final boolean[] consumed = new boolean[] { false };
        Panel root = new Panel(new LinearLayout(Direction.VERTICAL));
        root.addComponent(
            new Label(
                messages().dangerousSqlConfirmationMessage(SafetyGuard.destructiveOperation(statement), requiredConfirmation, production)
            )
        );
        root.addComponent(confirmation);
        Panel buttons = new Panel(new LinearLayout(Direction.HORIZONTAL));
        buttons.addComponent(
            new Button(
                messages().runAnyway(),
                new Runnable() {
                    public void run() {
                        if (consumed[0]) {
                            return;
                        }
                        if (!requiredConfirmation.equals(confirmation.getText())) {
                            session.markDangerousSqlConfirmationMismatch();
                            refresh();
                            return;
                        }
                        consumed[0] = true;
                        session.runCurrentBufferWithUnsafeConfirmation(editorText, cursorOffset, requiredConfirmation);
                        resultScrollOffset = 0;
                        resultHorizontalOffset = 0;
                        closeDialog(dialog[0]);
                        refresh();
                    }
                }
            )
        );
        buttons.addComponent(
            new Button(
                messages().cancel(),
                new Runnable() {
                    public void run() {
                        if (consumed[0]) {
                            return;
                        }
                        consumed[0] = true;
                        session.markDangerousSqlCanceled();
                        closeDialog(dialog[0]);
                        refresh();
                    }
                }
            )
        );
        root.addComponent(buttons);
        dialog[0] = confirmationWindow(messages().dangerousSqlConfirmationTitle(production), root);
        addOrRenderWindow(
            dialog[0],
            messages().dangerousSqlConfirmationMessage(SafetyGuard.destructiveOperation(statement), requiredConfirmation, production)
        );
    }

    public void showHelp() {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        activeHelpWindow = helpWindow();
        WindowBasedTextGUI textGUI = current.window().getTextGUI();
        if (textGUI != null) {
            textGUI.addWindow(activeHelpWindow);
        } else {
            current.resultsText().setText(messages().helpBody());
        }
    }

    public BasicWindow activeHelpWindow() {
        return activeHelpWindow;
    }

    public String languageName() {
        return language.name();
    }

    public boolean closeRequested() {
        return closeRequested;
    }

    public void resize(TerminalSize terminalSize) {
        layout.resize(ensureBuilt(), terminalSize);
    }

    public String focusName() {
        return focusTarget.name;
    }

    private void requestClose() {
        closeRequested = true;
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        current.window().setVisible(false);
        current.window().close();
    }

    private void refresh() {
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        current.refresh(session.dashboardState());
        refreshEditorDiagnostics(current);
        renderResultsViewport(current);
    }

    private void scrollResults(int delta) {
        resultScrollOffset = Math.max(0, resultScrollOffset + delta);
        renderResultsViewport(ensureBuilt());
    }

    private void scrollResultsHorizontally(int delta) {
        resultHorizontalOffset = Math.max(0, resultHorizontalOffset + delta);
        renderResultsViewport(ensureBuilt());
    }

    private void nextResultPage() {
        if (session.nextResultPage()) {
            resultScrollOffset = 0;
            resultHorizontalOffset = 0;
            refresh();
        }
    }

    private void previousResultPage() {
        if (session.previousResultPage()) {
            resultScrollOffset = 0;
            resultHorizontalOffset = 0;
            refresh();
        }
    }

    private void renderResultsViewport(Gui2WorkspaceLayout.WorkspaceComponents current) {
        WorkspaceDashboardRenderer.DashboardState state = session.dashboardState();
        TuiMessages messages = messages();
        String content = Gui2WorkspaceLayout.resultText(state, messages);
        SqlExecutionResult result = session.lastExecutionResult() == null ? new SqlExecutionResult(content) : session.lastExecutionResult();
        ResultsPanelComponent.RenderedPanel rendered = ResultsPanelComponent.success(result).render(
            resultsViewportRows(current),
            WorkspaceFocus.RESULTS,
            resultScrollOffset,
            resultHorizontalOffset,
            resultsViewportColumns(current),
            messages
        );
        List<String> lines = new ArrayList<String>(rendered.lines());
        if (!result.hasTabularRows() && !lines.isEmpty() && (lines.get(0).startsWith("Results") || lines.get(0).startsWith("Resultados"))) {
            lines.remove(0);
        }
        current.resultsText().setText(joinLines(lines));
    }

    private void refreshEditorDiagnostics(Gui2WorkspaceLayout.WorkspaceComponents current) {
        WorkspaceDashboardRenderer.DashboardState state = session.dashboardState();
        TuiMessages messages = messages();
        String baseStatus = messages.statusText(state);
        List<SqlDiagnostic> diagnostics = SqlDiagnostics.analyze(current.sqlEditor().getText(), activeDialect(state));
        if (!diagnostics.isEmpty()) {
            current.statusText().setText(baseStatus + " | " + messages.diagnosticStatus(diagnostics.get(0)));
        } else {
            current.statusText().setText(baseStatus);
        }
    }

    private static SqlDialect activeDialect(WorkspaceDashboardRenderer.DashboardState state) {
        for (WorkspaceDashboardRenderer.ConnectionSummary connection : state.connections()) {
            if (connection.active()) {
                return SqlDialect.fromDatabaseTypeName(connection.databaseType());
            }
        }
        return SqlDialect.GENERIC;
    }

    private static boolean isEditorMetadata(WorkspaceCommand.Type type) {
        return type == WorkspaceCommand.Type.TABLES || type == WorkspaceCommand.Type.DESC || type == WorkspaceCommand.Type.INDEXES;
    }

    private static int resultsViewportRows(Gui2WorkspaceLayout.WorkspaceComponents current) {
        TerminalSize size = current.resultsPanel().getPreferredSize();
        return Math.max(1, (size == null ? 8 : size.getRows()) - 1);
    }

    private static int resultsViewportColumns(Gui2WorkspaceLayout.WorkspaceComponents current) {
        TerminalSize size = current.resultsPanel().getPreferredSize();
        return Math.max(20, (size == null ? 80 : size.getColumns()) - 2);
    }

    private static String joinLines(List<String> lines) {
        StringBuilder joined = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                joined.append(System.lineSeparator());
            }
            joined.append(lines.get(i));
        }
        return joined.toString();
    }

    private BasicWindow helpWindow() {
        final BasicWindow window = new BasicWindow(messages().helpTitle());
        Panel root = new Panel(new LinearLayout(Direction.VERTICAL));
        root.addComponent(new Label(messages().helpBody()));
        root.addComponent(
            new Button(
                messages().close(),
                new Runnable() {
                    public void run() {
                        window.close();
                        activeHelpWindow = null;
                    }
                }
            )
        );
        window.setHints(Arrays.asList(Window.Hint.CENTERED, Window.Hint.MODAL));
        window.setCloseWindowWithEscape(true);
        window.setComponent(root);
        return window;
    }

    private TuiMessages messages() {
        return new TuiMessages(language);
    }

    private void moveFocus(FocusDirection direction) {
        if (direction == FocusDirection.NEXT) {
            focus(focusTarget.next());
        } else {
            focus(focusTarget.previous());
        }
    }

    private void focus(FocusTarget target) {
        focusTarget = target;
        Gui2WorkspaceLayout.WorkspaceComponents current = ensureBuilt();
        if (target == FocusTarget.CATEGORY_MENU) {
            current.window().setFocusedInteractable(current.categoryList());
            current.categoryList().takeFocus();
        } else if (target == FocusTarget.ACTION_PANE) {
            current.window().setFocusedInteractable(current.actionPane());
            current.actionPane().takeFocus();
        } else if (target == FocusTarget.EDITOR) {
            current.window().setFocusedInteractable(current.sqlEditor());
            current.sqlEditor().takeFocus();
        }
    }

    private Gui2WorkspaceLayout.WorkspaceComponents ensureBuilt() {
        if (components == null) {
            return build();
        }
        return components;
    }

    private static int caretOffset(Gui2WorkspaceLayout.WorkspaceComponents components) {
        String text = components.sqlEditor().getText();
        com.googlecode.lanterna.TerminalPosition caretPosition = components.sqlEditor().getCaretPosition();
        int targetRow = Math.max(0, caretPosition.getRow());
        int targetColumn = Math.max(0, caretPosition.getColumn());
        int offset = 0;
        int row = 0;
        while (row < targetRow && offset < text.length()) {
            int lineBreak = text.indexOf('\n', offset);
            if (lineBreak < 0) {
                return text.length();
            }
            offset = lineBreak + 1;
            row++;
        }
        int lineEnd = text.indexOf('\n', offset);
        if (lineEnd < 0) {
            lineEnd = text.length();
        }
        return Math.min(lineEnd, offset + targetColumn);
    }

    private static Character lowerCharacter(KeyStroke keyStroke) {
        Character character = keyStroke.getCharacter();
        return character == null ? null : Character.toLowerCase(character.charValue());
    }

    private static boolean isWorkspaceShortcut(KeyStroke keyStroke) {
        KeyType keyType = keyStroke.getKeyType();
        Character character = lowerCharacter(keyStroke);
        return (
            keyType == KeyType.Tab ||
            keyType == KeyType.ReverseTab ||
            keyType == KeyType.PageDown ||
            keyType == KeyType.PageUp ||
            keyType == KeyType.ArrowDown ||
            keyType == KeyType.ArrowUp ||
            keyType == KeyType.ArrowLeft ||
            keyType == KeyType.ArrowRight ||
            isNonTypingHelpShortcut(keyStroke) ||
            keyType == KeyType.F2 ||
            keyType == KeyType.F3 ||
            keyType == KeyType.F5 ||
            keyType == KeyType.F6 ||
            keyType == KeyType.F7 ||
            keyType == KeyType.F8 ||
            keyType == KeyType.F9 ||
            keyType == KeyType.F10 ||
            keyType == KeyType.Escape ||
            (keyStroke.isShiftDown() && keyType == KeyType.Tab) ||
            (keyStroke.isCtrlDown() &&
                (Character.valueOf('b').equals(character) ||
                    Character.valueOf('e').equals(character) ||
                    Character.valueOf('h').equals(character) ||
                    Character.valueOf('l').equals(character) ||
                    Character.valueOf('r').equals(character)))
        );
    }

    private static boolean isEditorTextInput(KeyStroke keyStroke) {
        KeyType keyType = keyStroke.getKeyType();
        return (
            keyType == KeyType.Character ||
            keyType == KeyType.Enter ||
            keyType == KeyType.Backspace ||
            keyType == KeyType.Delete ||
            keyType == KeyType.ArrowDown ||
            keyType == KeyType.ArrowUp ||
            keyType == KeyType.ArrowLeft ||
            keyType == KeyType.ArrowRight ||
            keyType == KeyType.Home ||
            keyType == KeyType.End
        );
    }

    private static boolean isCategoryNavigation(KeyStroke keyStroke) {
        return keyStroke.getKeyType() == KeyType.ArrowDown || keyStroke.getKeyType() == KeyType.ArrowUp;
    }

    private static boolean isActionNavigation(KeyStroke keyStroke) {
        return keyStroke.getKeyType() == KeyType.ArrowDown || keyStroke.getKeyType() == KeyType.ArrowUp;
    }

    private boolean shouldHandleHelpShortcut(KeyStroke keyStroke) {
        return isNonTypingHelpShortcut(keyStroke) || (isQuestionHelpShortcut(keyStroke) && focusTarget != FocusTarget.EDITOR);
    }

    private boolean isDirty(Gui2WorkspaceLayout.WorkspaceComponents current) {
        String clean = editorCleanSnapshot == null ? "" : editorCleanSnapshot;
        String currentText = current.sqlEditor().getText() == null ? "" : current.sqlEditor().getText();
        return !clean.equals(currentText);
    }

    private static boolean isHelpShortcut(KeyStroke keyStroke) {
        return isNonTypingHelpShortcut(keyStroke) || isQuestionHelpShortcut(keyStroke);
    }

    private static boolean isNonTypingHelpShortcut(KeyStroke keyStroke) {
        Character character = lowerCharacter(keyStroke);
        return (
            keyStroke.getKeyType() == KeyType.F1 ||
            (keyStroke.isCtrlDown() && Character.valueOf('h').equals(character)) ||
            (keyStroke.getKeyType() == KeyType.Character && Character.valueOf('\b').equals(character))
        );
    }

    private static boolean isQuestionHelpShortcut(KeyStroke keyStroke) {
        return keyStroke.getKeyType() == KeyType.Character && Character.valueOf('?').equals(keyStroke.getCharacter());
    }

    private enum FocusDirection {
        NEXT,
        PREVIOUS,
    }

    private enum FocusTarget {
        CATEGORY_MENU("category"),
        ACTION_PANE("action"),
        EDITOR("editor"),
        RESULTS("results"),
        FOOTER("footer");

        private final String name;

        FocusTarget(String name) {
            this.name = name;
        }

        public FocusTarget next() {
            FocusTarget[] values = values();
            return values[(ordinal() + 1) % values.length];
        }

        public FocusTarget previous() {
            FocusTarget[] values = values();
            return values[(ordinal() + values.length - 1) % values.length];
        }
    }
}
