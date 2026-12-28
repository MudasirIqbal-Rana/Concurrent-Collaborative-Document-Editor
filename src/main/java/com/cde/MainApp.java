
package com.cde;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Optional;

public class MainApp extends Application {

    private Stage stage;
    private BorderPane root;
    private TextArea editor;

    private Label documentTitle;
    private Label breadcrumbTitle;
    private Label saveStatus;
    private Label wordCountLabel;
    private Label characterCountLabel;
    private Label cursorLabel;

    private File currentFile;

    private boolean modified = false;
    private boolean loadingDocument = false;

    private static final String GREEN = "#22C55E";

    @Override
    public void start(Stage primaryStage) {

        stage = primaryStage;
        stage.setTitle("SyncSpace | Collaborative Document Editor");

        root = new BorderPane();
        root.getStyleClass().add("app-root");

        editor = new TextArea();
        editor.setWrapText(true);
        editor.setPromptText("Start writing your document...");
        editor.getStyleClass().add("document-editor");

        editor.textProperty().addListener((obs, oldValue, newValue) -> {
            if (!loadingDocument) {
                modified = true;
                updateSaveStatus();
            }
            updateDocumentStats();
        });

        editor.caretPositionProperty().addListener(
                (obs, oldValue, newValue) -> updateCursorPosition()
        );

        createLayout();

        Scene scene = new Scene(root, 1280, 780);
        scene.setFill(Color.web("#0B1120"));

        var stylesheet = getClass().getResource("/styles/app.css");

        var css = getClass().getResource("/styles/app.css");

        if (css == null) {
            throw new IllegalStateException("CSS file not found!");
        }

        scene.getStylesheets().add(css.toExternalForm());

        scene.getStylesheets().add(stylesheet.toExternalForm());

        scene.setOnKeyPressed(event -> {
            if (event.isControlDown()) {
                if (event.getCode() == KeyCode.S) {
                    saveDocument();
                    event.consume();
                } else if (event.getCode() == KeyCode.O) {
                    openDocument();
                    event.consume();
                } else if (event.getCode() == KeyCode.N) {
                    newDocument();
                    event.consume();
                }
            }
        });

        stage.setMinWidth(1050);
        stage.setMinHeight(650);

        stage.setWidth(1280);
        stage.setHeight(720);

        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();

        updateDocumentStats();
        updateCursorPosition();
        updateSaveStatus();
    }

    // =========================
    // MAIN LAYOUT
    // =========================

    private void createLayout() {

        root.setLeft(createSidebar());
        root.setTop(createTopBar());
        root.setCenter(createWorkspace());
        root.setBottom(createStatusBar());
    }

    // =========================
    // SIDEBAR
    // =========================

    private VBox createSidebar() {

        VBox sidebar = new VBox(28);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(215);
        sidebar.setMinWidth(195);
        sidebar.setPadding(new Insets(23, 14, 18, 14));

        HBox logo = new HBox(11);
        logo.setAlignment(Pos.CENTER_LEFT);

        Label logoIcon = new Label("S");
        logoIcon.getStyleClass().add("logo-icon");
        logoIcon.setMinSize(37, 37);
        logoIcon.setAlignment(Pos.CENTER);

        VBox brand = new VBox(3);

        Label brandName = new Label("SyncSpace");
        brandName.getStyleClass().add("brand-name");

        Label subtitle = new Label("COLLABORATIVE WORKSPACE");
        subtitle.getStyleClass().add("brand-subtitle");

        brand.getChildren().addAll(brandName, subtitle);
        logo.getChildren().addAll(logoIcon, brand);

        VBox navigation = new VBox(7);

        Label navHeading = sectionLabel("WORKSPACE");

        Button overview = navButton("⌂", "Overview", true);
        Button documents = navButton("▤", "Documents", false);
        Button shared = navButton("♧", "Shared with me", false);
        Button favorites = navButton("☆", "Favorites", false);

        overview.setOnAction(e ->
                showNotification("Overview selected"));

        documents.setOnAction(e ->
                editor.requestFocus());

        shared.setOnAction(e ->
                showNotification("Shared workspace is coming soon."));

        favorites.setOnAction(e ->
                showNotification("Favorites feature is coming soon."));

        navigation.getChildren().addAll(
                navHeading, overview, documents, shared, favorites
        );

        VBox documentsSection = new VBox(12);

        Label documentsHeading = sectionLabel("YOUR DOCUMENTS");

        Button newButton = new Button("+   New document");
        newButton.getStyleClass().add("new-document-button");
        newButton.setMaxWidth(Double.MAX_VALUE);
        newButton.setOnAction(e -> newDocument());

        Button currentDocument = navButton("▤", "Untitled Document", true);
        currentDocument.setOnAction(e -> editor.requestFocus());

        documentsSection.getChildren().addAll(
                documentsHeading, newButton, currentDocument
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox profile = new VBox(10);
        profile.getStyleClass().add("profile-card");
        profile.setPadding(new Insets(12));

        HBox profileRow = new HBox(10);
        profileRow.setAlignment(Pos.CENTER_LEFT);

        Label avatar = new Label("U");
        avatar.getStyleClass().add("profile-avatar");
        avatar.setMinSize(35, 35);
        avatar.setAlignment(Pos.CENTER);

        VBox profileInfo = new VBox(4);

        Label username = new Label("Workspace User");
        username.getStyleClass().add("profile-name");

        Label userRole = new Label("Personal Workspace");
        userRole.getStyleClass().add("muted-text");

        profileInfo.getChildren().addAll(username, userRole);
        profileRow.getChildren().addAll(avatar, profileInfo);
        profile.getChildren().add(profileRow);

        sidebar.getChildren().addAll(
                logo,
                navigation,
                documentsSection,
                spacer,
                profile
        );

        return sidebar;
    }

    // =========================
    // TOP BAR
    // =========================

    private HBox createTopBar() {

        HBox topBar = new HBox(13);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(12, 22, 12, 22));

        VBox titleBox = new VBox(4);

        documentTitle = new Label("Untitled Document");
        documentTitle.getStyleClass().add("document-title");

        saveStatus = new Label("● Saved");
        saveStatus.getStyleClass().add("saved-status");

        titleBox.getChildren().addAll(documentTitle, saveStatus);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button undo = toolbarButton("↶");
        undo.setTooltip(new Tooltip("Undo"));
        undo.setOnAction(e -> editor.undo());

        Button redo = toolbarButton("↷");
        redo.setTooltip(new Tooltip("Redo"));
        redo.setOnAction(e -> editor.redo());

        Button open = toolbarButton("Open");
        open.setOnAction(e -> openDocument());

        Button save = new Button("Save  ↓");
        save.getStyleClass().add("primary-button");
        save.setOnAction(e -> saveDocument());

        HBox online = new HBox(7);
        online.setAlignment(Pos.CENTER);

        Circle dot = new Circle(4, Color.web(GREEN));

        Label onlineText = new Label("Online");
        onlineText.getStyleClass().add("online-text");

        online.getChildren().addAll(dot, onlineText);

        topBar.getChildren().addAll(
                titleBox, spacer, undo, redo, open, save, online
        );

        return topBar;
    }

    // =========================
    // WORKSPACE
    // =========================

    private HBox createWorkspace() {

        HBox workspace = new HBox();
        workspace.getStyleClass().add("workspace");

        VBox editorPanel = createEditorPanel();
        VBox rightPanel = createRightPanel();

        HBox.setHgrow(editorPanel, Priority.ALWAYS);

        workspace.getChildren().addAll(editorPanel, rightPanel);

        return workspace;
    }

    // =========================
    // EDITOR PANEL
    // =========================

    private VBox createEditorPanel() {

        VBox panel = new VBox(16);
        panel.getStyleClass().add("editor-panel");
        panel.setPadding(new Insets(22, 25, 18, 25));

        HBox breadcrumb = new HBox(8);
        breadcrumb.setAlignment(Pos.CENTER_LEFT);

        Label folder = new Label("Documents");
        folder.getStyleClass().add("breadcrumb-muted");

        Label separator = new Label("/");
        separator.getStyleClass().add("breadcrumb-muted");

        breadcrumbTitle = new Label("Untitled Document");
        breadcrumbTitle.getStyleClass().add("breadcrumb-current");

        breadcrumb.getChildren().addAll(
                folder, separator, breadcrumbTitle
        );

        HBox formatting = new HBox(7);
        formatting.getStyleClass().add("formatting-toolbar");
        formatting.setAlignment(Pos.CENTER_LEFT);
        formatting.setPadding(new Insets(8));

        Button heading = formatButton("H1");
        heading.setOnAction(e -> insertText("# Heading\n"));

        Button bold = formatButton("B");
        bold.getStyleClass().add("bold-button");
        bold.setOnAction(e -> insertText("**Bold text**"));

        Button italic = formatButton("I");
        italic.setStyle("-fx-font-style: italic;");
        italic.setOnAction(e -> insertText("*Italic text*"));

        Button underline = formatButton("U");
        underline.setStyle("-fx-underline: true;");
        underline.setOnAction(e -> insertText("<u>Underlined text</u>"));

        Separator separator1 = new Separator();
        separator1.setOrientation(javafx.geometry.Orientation.VERTICAL);
        separator1.setPrefHeight(23);

        Button bullet = formatButton("•  List");
        bullet.setOnAction(e -> insertText("\n- List item\n"));

        Button code = formatButton("</>");
        code.setOnAction(e ->
                insertText("\n```\nYour code here\n```\n"));

        Button quote = formatButton("❝");
        quote.setOnAction(e -> insertText("\n> Quote\n"));

        formatting.getChildren().addAll(
                heading, bold, italic, underline,
                separator, bullet, code, quote
        );

        VBox editorContainer = new VBox();
        editorContainer.getStyleClass().add("editor-container");
        VBox.setVgrow(editorContainer, Priority.ALWAYS);

        editorContainer.getChildren().add(editor);
        VBox.setVgrow(editor, Priority.ALWAYS);

        panel.getChildren().addAll(
                breadcrumb, formatting, editorContainer
        );

        VBox.setVgrow(editorContainer, Priority.ALWAYS);

        return panel;
    }

    // =========================
    // RIGHT PANEL
    // =========================

    private VBox createRightPanel() {

        VBox panel = new VBox(22);
        panel.getStyleClass().add("right-panel");
        panel.setPadding(new Insets(22, 16, 18, 16));
        panel.setPrefWidth(245);
        panel.setMinWidth(225);

        // Collaborators

        VBox collaborators = new VBox(13);

        Label heading = panelHeading("Collaborators");
        Label subtitle = mutedLabel("People in this workspace");

        HBox person1 = createPerson(
                "AR", "Alex Rivera", "Editing", "#4F46E5"
        );

        HBox person2 = createPerson(
                "JD", "Jordan Davis", "Viewing", "#0891B2"
        );

        HBox person3 = createPerson(
                "SM", "Sarah Miller", "Viewing", "#B45309"
        );

        collaborators.getChildren().addAll(
                heading, subtitle, person1, person2, person3
        );

        // Activity

        VBox activity = new VBox(13);

        Label activityHeading = panelHeading("Recent Activity");

        activity.getChildren().addAll(
                activityHeading,
                createActivity(
                        "Document created",
                        "Workspace initialized",
                        "Just now"
                ),
                createActivity(
                        "Collaboration enabled",
                        "Workspace is ready",
                        "Today"
                )
        );

        // Version history

        VBox versions = new VBox(12);

        Label versionHeading = panelHeading("Version History");

        Label versionNumber = new Label("●  Version 1.0");
        versionNumber.getStyleClass().add("version-current");

        Label versionInfo = mutedLabel("Current document");

        Button historyButton = new Button("View all versions");
        historyButton.getStyleClass().add("secondary-button");
        historyButton.setMaxWidth(Double.MAX_VALUE);

        historyButton.setOnAction(e ->
                showNotification(
                        "Version history will be connected to document snapshots."
                )
        );

        versions.getChildren().addAll(
                versionHeading,
                versionNumber,
                versionInfo,
                historyButton
        );

        panel.getChildren().addAll(
                collaborators,
                createDivider(),
                activity,
                createDivider(),
                versions
        );

        return panel;
    }

    // =========================
    // STATUS BAR
    // =========================

    private HBox createStatusBar() {

        HBox bar = new HBox(20);
        bar.getStyleClass().add("status-bar");
        bar.setPadding(new Insets(9, 22, 9, 22));
        bar.setAlignment(Pos.CENTER_LEFT);

        wordCountLabel = mutedLabel("Words: 0");
        characterCountLabel = mutedLabel("Characters: 0");
        cursorLabel = mutedLabel("Line: 1  Column: 1");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label language = mutedLabel("Plain Text");

        bar.getChildren().addAll(
                wordCountLabel,
                characterCountLabel,
                cursorLabel,
                spacer,
                language
        );

        return bar;
    }

    // =========================
    // UI HELPERS
    // =========================

    private Label sectionLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-label");
        return label;
    }

    private Label mutedLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted-text");
        return label;
    }

    private Label panelHeading(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("panel-heading");
        return label;
    }

    private Button navButton(
            String icon,
            String text,
            boolean active
    ) {

        Button button = new Button(icon + "    " + text);
        button.getStyleClass().add("nav-button");

        if (active) {
            button.getStyleClass().add("nav-button-active");
        }

        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);

        return button;
    }

    private Button toolbarButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("toolbar-button");
        return button;
    }

    private Button formatButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("format-button");
        return button;
    }

    private HBox createPerson(
            String initials,
            String name,
            String status,
            String color
    ) {

        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        Label avatar = new Label(initials);
        avatar.getStyleClass().add("collaborator-avatar");
        avatar.setStyle("-fx-background-color: " + color + ";");
        avatar.setMinSize(34, 34);
        avatar.setAlignment(Pos.CENTER);

        VBox info = new VBox(4);

        Label nameLabel = new Label(name);
        nameLabel.getStyleClass().add("collaborator-name");

        Label statusLabel = mutedLabel(status);

        info.getChildren().addAll(nameLabel, statusLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Circle dot = new Circle(
                4,
                Color.web(status.equals("Editing") ? GREEN : "#64748B")
        );

        row.getChildren().addAll(avatar, info, spacer, dot);

        return row;
    }

    private VBox createActivity(
            String title,
            String description,
            String time
    ) {

        VBox item = new VBox(5);
        item.getStyleClass().add("activity-item");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("activity-title");

        Label descriptionLabel = mutedLabel(description);
        Label timeLabel = mutedLabel(time);

        item.getChildren().addAll(
                titleLabel, descriptionLabel, timeLabel
        );

        return item;
    }

    private Separator createDivider() {
        Separator separator = new Separator();
        separator.getStyleClass().add("panel-divider");
        return separator;
    }

    // =========================
    // DOCUMENT OPERATIONS
    // =========================

    private void newDocument() {

        if (!confirmDiscardChanges()) {
            return;
        }

        loadingDocument = true;
        editor.clear();
        loadingDocument = false;

        currentFile = null;
        modified = false;

        setDocumentTitle("Untitled Document");

        updateSaveStatus();
        updateDocumentStats();
        updateCursorPosition();

        editor.requestFocus();
    }

    private void openDocument() {

        if (!confirmDiscardChanges()) {
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Open Document");

        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(
                        "Text Files", "*.txt", "*.md", "*.java"
                ),
                new FileChooser.ExtensionFilter(
                        "All Files", "*.*"
                )
        );

        File selected = chooser.showOpenDialog(stage);

        if (selected == null) {
            return;
        }

        try {

            String content = Files.readString(selected.toPath());

            loadingDocument = true;
            editor.setText(content);
            loadingDocument = false;

            currentFile = selected;
            modified = false;

            setDocumentTitle(selected.getName());

            updateSaveStatus();
            updateDocumentStats();
            updateCursorPosition();

        } catch (IOException exception) {

            loadingDocument = false;

            showError(
                    "Unable to open document",
                    exception.getMessage()
            );
        }
    }

    private void saveDocument() {

        File fileToSave = currentFile;

        if (fileToSave == null) {

            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Document");
            chooser.setInitialFileName("Untitled.txt");

            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter(
                            "Text Files", "*.txt"
                    ),
                    new FileChooser.ExtensionFilter(
                            "Markdown Files", "*.md"
                    ),
                    new FileChooser.ExtensionFilter(
                            "Java Files", "*.java"
                    )
            );

            fileToSave = chooser.showSaveDialog(stage);

            if (fileToSave == null) {
                return;
            }
        }

        try {

            Files.writeString(
                    fileToSave.toPath(),
                    editor.getText()
            );

            currentFile = fileToSave;
            modified = false;

            setDocumentTitle(fileToSave.getName());
            updateSaveStatus();

            showNotification("Document saved successfully.");

        } catch (IOException exception) {

            showError(
                    "Unable to save document",
                    exception.getMessage()
            );
        }
    }

    private boolean confirmDiscardChanges() {

        if (!modified) {
            return true;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle("Unsaved Changes");
        alert.setHeaderText("You have unsaved changes.");
        alert.setContentText(
                "Do you want to discard your changes?"
        );

        ButtonType discard = new ButtonType(
                "Discard",
                ButtonBar.ButtonData.YES
        );

        ButtonType cancel = new ButtonType(
                "Cancel",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        alert.getButtonTypes().setAll(discard, cancel);

        Optional<ButtonType> result = alert.showAndWait();

        return result.isPresent() && result.get() == discard;
    }

    private void setDocumentTitle(String title) {

        documentTitle.setText(title);
        breadcrumbTitle.setText(title);
    }

    // =========================
    // EDITOR OPERATIONS
    // =========================

    private void insertText(String text) {
        editor.insertText(editor.getCaretPosition(), text);
        editor.requestFocus();
    }

    // =========================
    // DOCUMENT STATISTICS
    // =========================

    private void updateDocumentStats() {

        if (wordCountLabel == null) {
            return;
        }

        String content = editor.getText();
        String trimmed = content.trim();

        int words = trimmed.isEmpty()
                ? 0
                : trimmed.split("\\s+").length;

        wordCountLabel.setText("Words: " + words);

        characterCountLabel.setText(
                "Characters: " + content.length()
        );
    }

    private void updateCursorPosition() {

        if (cursorLabel == null) {
            return;
        }

        String content = editor.getText();
        int position = editor.getCaretPosition();

        int line = 1;
        int column = 1;

        for (int i = 0; i < position && i < content.length(); i++) {

            if (content.charAt(i) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
        }

        cursorLabel.setText(
                "Line: " + line + "  Column: " + column
        );
    }

    private void updateSaveStatus() {

        if (saveStatus == null) {
            return;
        }

        if (modified) {
            saveStatus.setText("● Unsaved changes");
            saveStatus.getStyleClass().remove("saved-status");
            if (!saveStatus.getStyleClass().contains("unsaved-status")) {
                saveStatus.getStyleClass().add("unsaved-status");
            }
        } else {
            saveStatus.setText("● Saved");
            saveStatus.getStyleClass().remove("unsaved-status");
            if (!saveStatus.getStyleClass().contains("saved-status")) {
                saveStatus.getStyleClass().add("saved-status");
            }
        }
    }

    // =========================
    // ALERTS
    // =========================

    private void showNotification(String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("SyncSpace");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show();
    }

    private void showError(String title, String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("SyncSpace Error");
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // =========================
    // APPLICATION SHUTDOWN
    // =========================

    @Override
    public void stop() {

        if (modified) {
            System.out.println(
                    "Application closed with unsaved document changes."
            );
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
