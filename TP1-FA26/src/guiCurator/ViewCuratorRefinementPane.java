package guiCurator;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import database.DatabaseCurationDAO;
import entityClasses.CuratorAIService;
import entityClasses.CuratorAIService.RefinementAuditRecord;
import entityClasses.LessonLearned;
import entityClasses.User;
import guiTools.LessonValidation;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/*******
 * <p> Title: ViewCuratorRefinementPane Class. </p>
 *
 * <p> Description: Reusable JavaFX workspace implementing TP3 Curator Epic 1
 * (US-S1.1 AI Keyword and Synonym Extraction, US-S1.2 Tag Approval and Editing,
 * US-S1.3 Enhanced Search Matching) and Curator Epic 2 (US-S2.1 Clarity and Structure
 * Suggestions, US-S2.2 Side-by-Side Diff and Audit Trail). Designed to drop directly into
 * a Tab alongside {@link ViewEffortStatsPane} or launch standalone. </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Backend NLP and DAO logic validated
 * by {@code testing.CuratorEpics12JUnitTest}; interactive UI flows validated by Manual Tests
 * MT-01 and MT-02 in {@code Manual Tests.pdf}. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-29 TP3 Epic 1 and Epic 2 JavaFX Workspace
 */
public class ViewCuratorRefinementPane extends BorderPane {

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final DatabaseCurationDAO curationDAO;
    private final User activeUser;
    private final List<LessonLearned> masterLessons = new ArrayList<>();
    private final Map<Integer, String> approvedTagsCache = new HashMap<>();

    private final ObservableList<LessonLearned> displayedLessons = FXCollections.observableArrayList();
    private final ObservableList<RefinementAuditRecord> auditItems = FXCollections.observableArrayList();

    // Top Enhanced Search & Lesson Table
    private final TextField textEnhancedSearch = new TextField();
    private final TableView<LessonLearned> tableLessons = new TableView<>();

    // Epic 1 Controls (Tags)
    private final TextField textApprovedTags = new TextField();

    // Epic 2 Controls (Clarity Suggestions & Side-by-Side Diff)
    private final TextArea textClaritySuggestions = new TextArea();
    private final TextField textOriginalTitle = new TextField();
    private final TextArea textOriginalDesc = new TextArea();
    private final TextField textRefinedTitle = new TextField();
    private final TextArea textRefinedDesc = new TextArea();
    private final TableView<RefinementAuditRecord> tableAuditTrail = new TableView<>();

    private final Label labelStatus = new Label("Select a lesson to generate AI search tags (Epic 1) or refine clarity (Epic 2).");

    /**
     * Constructs the Curator AI Search Tags and Lesson Refinement pane.
     *
     * @param connection active JDBC connection for {@link DatabaseCurationDAO}
     * @param activeUser currently logged-in Curator or Staff user
     * @param availableLessons list of LessonLearned instances available for curation
     * @throws SQLException if database initialization fails
     */
    public ViewCuratorRefinementPane(Connection connection, User activeUser, List<LessonLearned> availableLessons)
            throws SQLException {
        this.curationDAO = new DatabaseCurationDAO(connection);
        this.activeUser = activeUser;

        if (availableLessons != null) {
            this.masterLessons.addAll(availableLessons);
        }

        setPadding(new Insets(12));
        setStyle("-fx-background-color: #F8FAFC;");

        VBox content = new VBox(10);
        content.getChildren().addAll(
                buildTopSearchAndTableSection(),
                buildEpic1TagsSection(),
                buildEpic2DiffAndAuditSection(),
                labelStatus
        );
        VBox.setVgrow(content, Priority.ALWAYS);
        setCenter(content);

        labelStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1D4ED8;");
        labelStatus.setWrapText(true);

        reloadTagsCacheAndTable();
        refreshAuditTable();
    }

    /**
     * Launches this pane in a standalone window for isolated testing and grading verification.
     *
     * @param stage primary JavaFX stage
     * @param connection active JDBC connection
     * @param activeUser logged-in Curator/Staff user
     * @param availableLessons sample or persistent lessons
     * @throws SQLException if DAO initialization fails
     */
    public static void displayStandaloneWindow(Stage stage, Connection connection,
                                               User activeUser, List<LessonLearned> availableLessons)
            throws SQLException {
        ViewCuratorRefinementPane pane = new ViewCuratorRefinementPane(connection, activeUser, availableLessons);
        Scene scene = new Scene(pane, 1150, 780);
        stage.setTitle("Lessons Learned System — Curator AI Search Tags & Refinement (Epics 1 & 2)");
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Builds the Enhanced Search bar (US-S1.3) and lesson selector table.
     *
     * @return configured VBox
     */
    private VBox buildTopSearchAndTableSection() {
        VBox box = new VBox(6);
        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 6;");

        Label lblHeading = new Label("1. Enhanced Search (Matches Body Text + Curator-Approved Tags: US-S1.3)");
        lblHeading.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        textEnhancedSearch.setPromptText("Try searching a synonym tag (e.g., 'persistence', 'sqli', 'mvc', 'qa')...");
        HBox.setHgrow(textEnhancedSearch, Priority.ALWAYS);

        Button btnSearch = new Button("Enhanced Search");
        btnSearch.setStyle("-fx-background-color: #0284C7; -fx-text-fill: white; -fx-font-weight: bold;");
        btnSearch.setOnAction(e -> handleEnhancedSearch());

        Button btnReset = new Button("Show All");
        btnReset.setStyle("-fx-background-color: #475569; -fx-text-fill: white;");
        btnReset.setOnAction(e -> {
            textEnhancedSearch.clear();
            displayedLessons.setAll(masterLessons);
            setStatus("Displaying all " + masterLessons.size() + " lessons.", "#1D4ED8");
        });

        HBox searchRow = new HBox(8, textEnhancedSearch, btnSearch, btnReset);
        searchRow.setAlignment(Pos.CENTER_LEFT);

        // WHY: Use direct property lambdas instead of PropertyValueFactory to avoid Java 25
        // modular reflection issues, and individual add() calls to avoid generic varargs warnings.
        TableColumn<LessonLearned, Integer> colId = new TableColumn<>("ID");
        colId.setPrefWidth(55);
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getId()).asObject());

        TableColumn<LessonLearned, String> colTitle = new TableColumn<>("Title");
        colTitle.setPrefWidth(260);
        colTitle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTitle()));

        TableColumn<LessonLearned, String> colCat = new TableColumn<>("Category");
        colCat.setPrefWidth(105);
        colCat.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));

        TableColumn<LessonLearned, String> colTags = new TableColumn<>("Approved Search Tags");
        colTags.setPrefWidth(460);
        colTags.setCellValueFactory(d -> new SimpleStringProperty(
                approvedTagsCache.getOrDefault(d.getValue().getId(), "(none)")));

        tableLessons.getColumns().clear();
        tableLessons.getColumns().add(colId);
        tableLessons.getColumns().add(colTitle);
        tableLessons.getColumns().add(colCat);
        tableLessons.getColumns().add(colTags);
        tableLessons.setItems(displayedLessons);
        tableLessons.setPrefHeight(140);

        tableLessons.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateSelectedLesson(newVal);
            }
        });

        box.getChildren().addAll(lblHeading, searchRow, tableLessons);
        return box;
    }

    /**
     * Builds the Epic 1 AI Search Term & Tag Approval section (US-S1.1, US-S1.2).
     *
     * @return configured VBox
     */
    private VBox buildEpic1TagsSection() {
        VBox box = new VBox(6);
        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 6;");

        Label lblHeading = new Label("2. Epic 1: AI-Assisted Search Term & Tag Generation (US-S1.1, US-S1.2)");
        lblHeading.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        textApprovedTags.setPromptText("Suggested / Approved comma-separated search tags...");
        HBox.setHgrow(textApprovedTags, Priority.ALWAYS);

        Button btnSuggestTags = new Button("Generate AI Tags & Synonyms");
        btnSuggestTags.setStyle("-fx-background-color: #2563EB; -fx-text-fill: white; -fx-font-weight: bold;");
        btnSuggestTags.setOnAction(e -> handleGenerateTags());

        Button btnSaveTags = new Button("Save Approved Tags");
        btnSaveTags.setStyle("-fx-background-color: #0D9488; -fx-text-fill: white; -fx-font-weight: bold;");
        btnSaveTags.setOnAction(e -> handleSaveApprovedTags());

        HBox row = new HBox(8, textApprovedTags, btnSuggestTags, btnSaveTags);
        row.setAlignment(Pos.CENTER_LEFT);

        box.getChildren().addAll(lblHeading, row);
        return box;
    }

    /**
     * Builds the Epic 2 Clarity Suggestions, Side-by-Side Diff, and Audit Trail section (US-S2.1, US-S2.2).
     *
     * @return configured VBox
     */
    private VBox buildEpic2DiffAndAuditSection() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 6;");
        VBox.setVgrow(box, Priority.ALWAYS);

        Label lblHeading = new Label("3. Epic 2: AI Clarity Suggestions, Side-by-Side Diff & Audit Trail (US-S2.1, US-S2.2)");
        lblHeading.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        Button btnAnalyze = new Button("Analyze Clarity & Generate Refined Draft");
        btnAnalyze.setStyle("-fx-background-color: #7C3AED; -fx-text-fill: white; -fx-font-weight: bold;");
        btnAnalyze.setOnAction(e -> handleAnalyzeAndDraft());

        Button btnCommit = new Button("Commit Refined Lesson & Save Audit Trail");
        btnCommit.setStyle("-fx-background-color: #16A34A; -fx-text-fill: white; -fx-font-weight: bold;");
        btnCommit.setOnAction(e -> handleCommitRefinement());

        HBox topActions = new HBox(10, btnAnalyze, btnCommit);
        topActions.setAlignment(Pos.CENTER_LEFT);

        textClaritySuggestions.setEditable(false);
        textClaritySuggestions.setWrapText(true);
        textClaritySuggestions.setPrefRowCount(3);
        textClaritySuggestions.setPromptText("AI clarity and structural suggestions will appear here...");

        // Left: Original (Read-Only)
        textOriginalTitle.setEditable(false);
        textOriginalTitle.setStyle("-fx-background-color: #F1F5F9;");
        textOriginalDesc.setEditable(false);
        textOriginalDesc.setWrapText(true);
        textOriginalDesc.setPrefRowCount(4);
        textOriginalDesc.setStyle("-fx-control-inner-background: #F1F5F9;");

        VBox leftOriginal = new VBox(4,
                new Label("Original Contributor Text (Read-Only):"),
                textOriginalTitle,
                textOriginalDesc);
        HBox.setHgrow(leftOriginal, Priority.ALWAYS);

        // Right: Refined Draft (Editable)
        textRefinedTitle.setPromptText("Refined Title (4-64 chars)");
        textRefinedDesc.setWrapText(true);
        textRefinedDesc.setPrefRowCount(4);
        textRefinedDesc.setPromptText("Curator Refined Description (10-1000 chars)...");

        VBox rightRefined = new VBox(4,
                new Label("Curator Refined Draft (Editable Side-by-Side Diff):"),
                textRefinedTitle,
                textRefinedDesc);
        HBox.setHgrow(rightRefined, Priority.ALWAYS);

        HBox diffPane = new HBox(12, leftOriginal, rightRefined);

        // Audit Trail Table
        TableColumn<RefinementAuditRecord, Integer> colAuditId = new TableColumn<>("Audit #");
        colAuditId.setPrefWidth(65);
        colAuditId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getId()).asObject());

        TableColumn<RefinementAuditRecord, Integer> colAuditLesson = new TableColumn<>("Lesson ID");
        colAuditLesson.setPrefWidth(75);
        colAuditLesson.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getLessonId()).asObject());

        TableColumn<RefinementAuditRecord, String> colAuditCurator = new TableColumn<>("Curator");
        colAuditCurator.setPrefWidth(120);
        colAuditCurator.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCuratorUsername()));

        TableColumn<RefinementAuditRecord, String> colAuditTime = new TableColumn<>("Edited At");
        colAuditTime.setPrefWidth(150);
        colAuditTime.setCellValueFactory(d -> new SimpleStringProperty(
                TIME_FMT.format(Instant.ofEpochMilli(d.getValue().getEditedAt()))));

        TableColumn<RefinementAuditRecord, String> colAuditChange = new TableColumn<>("Title Change (Original -> Refined)");
        colAuditChange.setPrefWidth(480);
        colAuditChange.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getOriginalTitle() + "  ->  " + d.getValue().getRefinedTitle()));

        tableAuditTrail.getColumns().clear();
        tableAuditTrail.getColumns().add(colAuditId);
        tableAuditTrail.getColumns().add(colAuditLesson);
        tableAuditTrail.getColumns().add(colAuditCurator);
        tableAuditTrail.getColumns().add(colAuditTime);
        tableAuditTrail.getColumns().add(colAuditChange);
        tableAuditTrail.setItems(auditItems);
        tableAuditTrail.setPrefHeight(110);
        VBox.setVgrow(tableAuditTrail, Priority.ALWAYS);

        box.getChildren().addAll(lblHeading, topActions, textClaritySuggestions, diffPane, tableAuditTrail);
        return box;
    }

    // =========================================================================
    // EVENT HANDLERS
    // =========================================================================

    private void populateSelectedLesson(LessonLearned lesson) {
        textApprovedTags.setText(approvedTagsCache.getOrDefault(lesson.getId(), ""));
        textOriginalTitle.setText(lesson.getTitle());
        textOriginalDesc.setText(lesson.getDescription());
        textRefinedTitle.setText(lesson.getTitle());
        textRefinedDesc.setText(lesson.getDescription());
        textClaritySuggestions.clear();
        setStatus("Selected Lesson #" + lesson.getId() + " (" + lesson.getTitle() + ").", "#1D4ED8");
    }

    private void handleEnhancedSearch() {
        String query = textEnhancedSearch.getText();
        List<LessonLearned> matches = new ArrayList<>();
        for (LessonLearned lesson : masterLessons) {
            String tags = approvedTagsCache.getOrDefault(lesson.getId(), "");
            if (CuratorAIService.matchesEnhancedSearch(lesson, tags, query)) {
                matches.add(lesson);
            }
        }
        displayedLessons.setAll(matches);
        if (matches.isEmpty()) {
            setStatus("Enhanced Search found 0 matches for \"" + query + "\".", "#D97706");
        } else {
            setStatus("Enhanced Search found " + matches.size() + " lesson(s) matching \"" + query + "\".", "#16A34A");
        }
    }

    private void handleGenerateTags() {
        LessonLearned selected = tableLessons.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setStatus("Select a lesson first to generate AI search terms.", "#D97706");
            return;
        }
        List<String> suggested = CuratorAIService.extractSuggestedTags(selected);
        textApprovedTags.setText(String.join(", ", suggested));
        setStatus("Generated " + suggested.size() + " suggested search terms for Lesson #" + selected.getId()
                + ". Review/edit them, then click Save Approved Tags.", "#2563EB");
    }

    private void handleSaveApprovedTags() {
        LessonLearned selected = tableLessons.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setStatus("Select a lesson first before saving tags.", "#D97706");
            return;
        }
        String curator = getCuratorUsername();
        try {
            if (curationDAO.saveApprovedTags(selected.getId(), textApprovedTags.getText(), curator)) {
                reloadTagsCacheAndTable();
                setStatus("Saved curator-approved search tags for Lesson #" + selected.getId() + ".", "#16A34A");
            }
        } catch (SQLException ex) {
            setStatus("Database error saving tags: " + ex.getMessage(), "#DC2626");
        }
    }

    private void handleAnalyzeAndDraft() {
        LessonLearned selected = tableLessons.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setStatus("Select a lesson first to analyze clarity.", "#D97706");
            return;
        }
        List<String> suggestions = CuratorAIService.analyzeClarity(selected);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < suggestions.size(); i++) {
            sb.append(i + 1).append(". ").append(suggestions.get(i));
            if (i < suggestions.size() - 1) {
                sb.append("\n");
            }
        }
        textClaritySuggestions.setText(sb.toString());
        textRefinedTitle.setText(CuratorAIService.generateRefinedTitle(selected));
        textRefinedDesc.setText(CuratorAIService.generateRefinedDraft(selected));
        setStatus("Clarity analysis complete for Lesson #" + selected.getId()
                + ". Compare side-by-side and click Commit to save.", "#7C3AED");
    }

    private void handleCommitRefinement() {
        LessonLearned selected = tableLessons.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setStatus("Select a lesson first to commit a refinement.", "#D97706");
            return;
        }

        String newTitle = textRefinedTitle.getText().trim();
        String newDesc = textRefinedDesc.getText().trim();
        String author = selected.getAuthor() != null && !selected.getAuthor().trim().isEmpty()
                ? selected.getAuthor()
                : "Contributor";
        String category = selected.getCategory() != null && !selected.getCategory().trim().isEmpty()
                ? selected.getCategory()
                : "General";

        // Reuse Foundations LessonValidation so curator edits always honor syntactic bounds
        String validationErr = LessonValidation.validate(newTitle, newDesc, author, category);
        if (validationErr != null) {
            setStatus(validationErr, "#DC2626");
            return;
        }

        RefinementAuditRecord audit = new RefinementAuditRecord(
                -1,
                selected.getId(),
                selected.getTitle(),
                selected.getDescription(),
                newTitle,
                newDesc,
                getCuratorUsername(),
                System.currentTimeMillis()
        );

        try {
            int auditId = curationDAO.recordRefinementAudit(audit);
            if (auditId > 0) {
                selected.setTitle(newTitle);
                selected.setDescription(newDesc);
                textOriginalTitle.setText(newTitle);
                textOriginalDesc.setText(newDesc);
                tableLessons.refresh();
                refreshAuditTable();
                setStatus("Committed refined Lesson #" + selected.getId()
                        + " and recorded Audit Entry #" + auditId + ".", "#16A34A");
            }
        } catch (SQLException ex) {
            setStatus("Database error recording refinement audit: " + ex.getMessage(), "#DC2626");
        }
    }

    private void reloadTagsCacheAndTable() {
        try {
            approvedTagsCache.clear();
            approvedTagsCache.putAll(curationDAO.getAllApprovedTagsMap());
        } catch (SQLException ex) {
            setStatus("Database error loading approved tags: " + ex.getMessage(), "#DC2626");
        }
        displayedLessons.setAll(masterLessons);
        tableLessons.refresh();
    }

    private void refreshAuditTable() {
        try {
            auditItems.setAll(curationDAO.getAllAuditRecords());
        } catch (SQLException ex) {
            setStatus("Database error loading audit trail: " + ex.getMessage(), "#DC2626");
        }
    }

    private String getCuratorUsername() {
        return (activeUser != null && activeUser.getUserName() != null && !activeUser.getUserName().trim().isEmpty())
                ? activeUser.getUserName().trim()
                : "Curator";
    }

    private void setStatus(String message, String hexColor) {
        labelStatus.setText(message);
        labelStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + hexColor + ";");
    }
}