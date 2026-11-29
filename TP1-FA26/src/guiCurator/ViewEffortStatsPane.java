package guiCurator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import database.DatabaseStatsDAO;
import entityClasses.EffortStatsAggregator;
import entityClasses.LessonLearned;
import entityClasses.MergedEffortStats;
import entityClasses.User;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/*******
 * <p> Title: ViewEffortStatsPane Class. </p>
 *
 * <p> Description: Reusable JavaFX UI workspace implementing TP3 Epic 3 (Multi-Instance
 * Time and Effort Merging + Statistical Summary Visualization) and Epic 4 (Granular
 * Visibility Control: Visible to Contributor vs. Staff/Curator Only). Designed so it can
 * either be embedded directly as a Tab inside the team's shared Curator/Staff dashboard
 * or launched standalone for rapid testing on {@code temp-prj}. </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Backend logic validated by
 * {@code testing.EffortStatsJUnitTest}; interactive UI selection, visibility toggling, and
 * Contributor view preview validated by Manual Tests MT-03 and MT-04 in {@code Manual Tests.pdf}. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-28 TP3 Epic 3 and Epic 4 JavaFX Workspace
 */
public class ViewEffortStatsPane extends BorderPane {

    private final DatabaseStatsDAO statsDAO;
    private final User activeUser;

    private final ObservableList<LessonLearned> lessonItems = FXCollections.observableArrayList();
    private final ObservableList<MergedEffortStats> statsItems = FXCollections.observableArrayList();

    private final TableView<LessonLearned> tableSourceLessons = new TableView<>();
    private final TableView<MergedEffortStats> tableMergedStats = new TableView<>();

    private final TextField textParentLessonId = new TextField();
    private final TextField textInternalNote = new TextField();
    private final CheckBox checkVisibleToContributor = new CheckBox("Visible to Contributor");
    private final Label labelStatus = new Label("Select 2 or more lessons (Ctrl/Shift + Click) to merge time & effort statistics.");

    /**
     * Constructs the Effort Statistics and Visibility Controls pane.
     *
     * @param connection active JDBC connection for {@link DatabaseStatsDAO}
     * @param activeUser currently logged-in Curator or Staff user
     * @param availableLessons list of LessonLearned instances available to merge
     * @throws SQLException if database initialization or initial load fails
     */
    public ViewEffortStatsPane(Connection connection, User activeUser, List<LessonLearned> availableLessons)
            throws SQLException {
        this.statsDAO = new DatabaseStatsDAO(connection);
        this.activeUser = activeUser;

        if (availableLessons != null) {
            this.lessonItems.setAll(availableLessons);
        }

        setPadding(new Insets(14));
        setStyle("-fx-background-color: #F8FAFC;");

        VBox content = new VBox(14);
        content.getChildren().addAll(
                buildTopSection(),
                buildBottomStatsSection()
        );
        VBox.setVgrow(content, Priority.ALWAYS);
        setCenter(content);

        refreshCuratorStatsTable();
    }

    /**
     * Convenience entry point to launch this pane in a standalone window for isolated testing
     * on {@code temp-prj} before integrating into the team's shared Curator TabPane.
     *
     * @param stage target JavaFX Stage
     * @param connection active JDBC connection
     * @param activeUser logged-in Curator/Staff user
     * @param availableLessons list of lessons to display for merging
     * @throws SQLException if DAO initialization fails
     */
    public static void displayStandaloneWindow(Stage stage, Connection connection,
                                               User activeUser, List<LessonLearned> availableLessons)
            throws SQLException {
        ViewEffortStatsPane pane = new ViewEffortStatsPane(connection, activeUser, availableLessons);
        Scene scene = new Scene(pane, 1080, 720);
        stage.setTitle("Lessons Learned System — Curator Effort Statistics & Visibility (Epic 3 & 4)");
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Builds the top section containing the multi-select LessonLearned table and merge controls (US-S3.1).
     *
     * @return configured VBox containing the source lesson table and merge toolbar
     */
    private VBox buildTopSection() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 6;");

        Label lblHeading = new Label("1. Select 2+ Lessons to Merge Time & Effort Data (US-S3.1)");
        lblHeading.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        // WHY: Enable MULTIPLE selection so curators can Ctrl/Shift-select 2+ lesson instances
        tableSourceLessons.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        tableSourceLessons.setPrefHeight(200);

        // WHY: Use direct property lambdas instead of PropertyValueFactory to avoid Java 25
        // modular reflection failures across entityClasses.
        TableColumn<LessonLearned, Integer> colId = new TableColumn<>("ID");
        colId.setPrefWidth(55);
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getId()).asObject());

        TableColumn<LessonLearned, String> colTitle = new TableColumn<>("Title");
        colTitle.setPrefWidth(250);
        colTitle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTitle()));

        TableColumn<LessonLearned, String> colCat = new TableColumn<>("Category");
        colCat.setPrefWidth(110);
        colCat.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));

        TableColumn<LessonLearned, Integer> colTime = new TableColumn<>("Time (min)");
        colTime.setPrefWidth(95);
        colTime.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getTimeSpentMinutes()).asObject());

        TableColumn<LessonLearned, String> colEffort = new TableColumn<>("Team Effort");
        colEffort.setPrefWidth(320);
        colEffort.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTeamEffort()));

        // WHY: Use individual add() calls instead of varargs setAll() to avoid Java 25
        // generic array creation warnings/errors when mixing Integer and String columns.
        tableSourceLessons.getColumns().clear();
        tableSourceLessons.getColumns().add(colId);
        tableSourceLessons.getColumns().add(colTitle);
        tableSourceLessons.getColumns().add(colCat);
        tableSourceLessons.getColumns().add(colTime);
        tableSourceLessons.getColumns().add(colEffort);
        tableSourceLessons.setItems(lessonItems);

        textParentLessonId.setPromptText("Parent Lesson ID (0 = Standalone)");
        textParentLessonId.setPrefWidth(200);

        textInternalNote.setPromptText("Optional Internal Staff/Curator Assessment Note...");
        HBox.setHgrow(textInternalNote, Priority.ALWAYS);

        checkVisibleToContributor.setSelected(false);

        Button btnMerge = new Button("Merge Selected Lessons");
        btnMerge.setStyle("-fx-background-color: #2563EB; -fx-text-fill: white; -fx-font-weight: bold;");
        btnMerge.setOnAction(e -> handleMergeSelected());

        HBox controlsRow = new HBox(10, textParentLessonId, textInternalNote, checkVisibleToContributor, btnMerge);
        controlsRow.setAlignment(Pos.CENTER_LEFT);

        box.getChildren().addAll(lblHeading, tableSourceLessons, controlsRow);
        return box;
    }

    /**
     * Builds the bottom section displaying merged statistics and visibility toggle controls (US-S3.2, US-S4.1, US-S4.2).
     *
     * @return configured VBox containing the merged statistics table and visibility controls
     */
    private VBox buildBottomStatsSection() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 6;");
        VBox.setVgrow(box, Priority.ALWAYS);

        Label lblHeading = new Label("2. Merged Statistical Summaries & Visibility Controls (US-S3.2, US-S4.1, US-S4.2)");
        lblHeading.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        TableColumn<MergedEffortStats, Integer> colStatId = new TableColumn<>("Stat ID");
        colStatId.setPrefWidth(65);
        colStatId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getId()).asObject());

        TableColumn<MergedEffortStats, Integer> colParent = new TableColumn<>("Parent ID");
        colParent.setPrefWidth(75);
        colParent.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getParentLessonId()).asObject());

        TableColumn<MergedEffortStats, String> colCat = new TableColumn<>("Category");
        colCat.setPrefWidth(120);
        colCat.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));

        TableColumn<MergedEffortStats, Integer> colCount = new TableColumn<>("Count");
        colCount.setPrefWidth(60);
        colCount.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getInstanceCount()).asObject());

        TableColumn<MergedEffortStats, Double> colMean = new TableColumn<>("Mean (m)");
        colMean.setPrefWidth(75);
        colMean.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getMeanMinutes()).asObject());

        TableColumn<MergedEffortStats, Double> colMedian = new TableColumn<>("Median (m)");
        colMedian.setPrefWidth(85);
        colMedian.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getMedianMinutes()).asObject());

        TableColumn<MergedEffortStats, Integer> colMin = new TableColumn<>("Min");
        colMin.setPrefWidth(55);
        colMin.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getMinMinutes()).asObject());

        TableColumn<MergedEffortStats, Integer> colMax = new TableColumn<>("Max");
        colMax.setPrefWidth(55);
        colMax.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getMaxMinutes()).asObject());

        TableColumn<MergedEffortStats, String> colVis = new TableColumn<>("Visibility");
        colVis.setPrefWidth(155);
        colVis.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getVisibilityLabel()));

        TableColumn<MergedEffortStats, String> colSummary = new TableColumn<>("Combined Effort Summary");
        colSummary.setPrefWidth(260);
        colSummary.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCombinedEffortSummary()));

        // WHY: Add columns individually to prevent unchecked generic varargs warnings across mixed column types.
        tableMergedStats.getColumns().clear();
        tableMergedStats.getColumns().add(colStatId);
        tableMergedStats.getColumns().add(colParent);
        tableMergedStats.getColumns().add(colCat);
        tableMergedStats.getColumns().add(colCount);
        tableMergedStats.getColumns().add(colMean);
        tableMergedStats.getColumns().add(colMedian);
        tableMergedStats.getColumns().add(colMin);
        tableMergedStats.getColumns().add(colMax);
        tableMergedStats.getColumns().add(colVis);
        tableMergedStats.getColumns().add(colSummary);
        tableMergedStats.setItems(statsItems);
        VBox.setVgrow(tableMergedStats, Priority.ALWAYS);

        Button btnToggleVisibility = new Button("Toggle Visibility (Contributor / Staff Only)");
        btnToggleVisibility.setStyle("-fx-background-color: #0D9488; -fx-text-fill: white; -fx-font-weight: bold;");
        btnToggleVisibility.setOnAction(e -> handleToggleVisibility());

        Button btnPreviewContributor = new Button("Preview Contributor View (US-S4.2)");
        btnPreviewContributor.setStyle("-fx-background-color: #475569; -fx-text-fill: white;");
        btnPreviewContributor.setOnAction(e -> handlePreviewContributorView());

        Button btnShowAllCurator = new Button("Show All (Curator View)");
        btnShowAllCurator.setStyle("-fx-background-color: #334155; -fx-text-fill: white;");
        btnShowAllCurator.setOnAction(e -> refreshCuratorStatsTable());

        Button btnDeleteStat = new Button("Delete Selected Summary");
        btnDeleteStat.setStyle("-fx-background-color: #DC2626; -fx-text-fill: white;");
        btnDeleteStat.setOnAction(e -> handleDeleteSelectedStat());

        HBox actionRow = new HBox(10, btnToggleVisibility, btnPreviewContributor, btnShowAllCurator, btnDeleteStat);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        labelStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #1D4ED8;");
        labelStatus.setWrapText(true);

        box.getChildren().addAll(lblHeading, tableMergedStats, actionRow, labelStatus);
        return box;
    }

    /**
     * Aggregates the curator's selected lessons and persists the resulting summary (US-S3.1).
     */
    private void handleMergeSelected() {
        List<LessonLearned> selected = new ArrayList<>(tableSourceLessons.getSelectionModel().getSelectedItems());
        if (selected.size() < EffortStatsAggregator.MIN_MERGE_INSTANCES) {
            setStatus("Error: Please select at least 2 lessons to merge time and effort statistics.", "#DC2626");
            return;
        }

        int parentId = 0;
        String rawParent = textParentLessonId.getText().trim();
        if (!rawParent.isEmpty()) {
            try {
                parentId = Math.max(0, Integer.parseInt(rawParent));
            } catch (NumberFormatException ex) {
                setStatus("Error: Parent Lesson ID must be a valid non-negative integer.", "#DC2626");
                return;
            }
        }

        String curatorName = (activeUser != null && activeUser.getUserName() != null)
                ? activeUser.getUserName()
                : "Curator";

        try {
            MergedEffortStats merged = EffortStatsAggregator.mergeLessons(
                    selected,
                    parentId,
                    curatorName,
                    textInternalNote.getText(),
                    checkVisibleToContributor.isSelected()
            );
            int newId = statsDAO.saveMergedStats(merged);
            if (newId > 0) {
                textInternalNote.clear();
                textParentLessonId.clear();
                refreshCuratorStatsTable();
                setStatus("Merged " + merged.getInstanceCount() + " lessons into Stat #" + newId
                        + " (" + merged.getVisibilityLabel() + ").", "#16A34A");
            } else {
                setStatus("Error: Could not save merged statistics to the database.", "#DC2626");
            }
        } catch (IllegalArgumentException | SQLException ex) {
            setStatus("Merge failed: " + ex.getMessage(), "#DC2626");
        }
    }

    /**
     * Toggles the visibility flag on the currently selected summary record (US-S4.1).
     */
    private void handleToggleVisibility() {
        MergedEffortStats selected = tableMergedStats.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setStatus("Select a merged statistical summary row first to toggle its visibility.", "#D97706");
            return;
        }
        boolean newState = !selected.isVisibleToContributor();
        try {
            if (statsDAO.updateStatsVisibility(selected.getId(), newState)) {
                refreshCuratorStatsTable();
                setStatus("Updated Stat #" + selected.getId() + " visibility to: "
                        + (newState ? "Visible to Contributor" : "Staff/Curator Only") + ".", "#16A34A");
            }
        } catch (SQLException ex) {
            setStatus("Database error updating visibility: " + ex.getMessage(), "#DC2626");
        }
    }

    /**
     * Demonstrates US-S4.2 and US-R1 by loading ONLY contributor-visible anonymized summaries
     * directly from the role-restricted SQL query.
     */
    private void handlePreviewContributorView() {
        try {
            List<MergedEffortStats> visibleOnly = statsDAO.getVisibleStatsForContributor(0);
            statsItems.setAll(visibleOnly);
            setStatus("Contributor Preview Active (US-S4.2): Showing " + visibleOnly.size()
                    + " anonymized summary record(s). All Staff/Curator Only records are hidden.", "#2563EB");
        } catch (SQLException ex) {
            setStatus("Database error loading contributor preview: " + ex.getMessage(), "#DC2626");
        }
    }

    /**
     * Deletes the currently selected statistical summary from persistent storage.
     */
    private void handleDeleteSelectedStat() {
        MergedEffortStats selected = tableMergedStats.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setStatus("Select a statistical summary row to delete.", "#D97706");
            return;
        }
        try {
            if (statsDAO.deleteMergedStats(selected.getId())) {
                refreshCuratorStatsTable();
                setStatus("Deleted Stat #" + selected.getId() + ".", "#16A34A");
            }
        } catch (SQLException ex) {
            setStatus("Database error deleting summary: " + ex.getMessage(), "#DC2626");
        }
    }

    /**
     * Reloads all merged statistical summaries from persistent storage for the Curator view.
     */
    private void refreshCuratorStatsTable() {
        try {
            List<MergedEffortStats> allStats = statsDAO.getAllMergedStats();
            statsItems.setAll(allStats);
        } catch (SQLException ex) {
            setStatus("Database error loading merged statistics: " + ex.getMessage(), "#DC2626");
        }
    }

    /**
     * Updates the bottom status label text and color.
     *
     * @param message status message to display
     * @param hexColor CSS hex color string (e.g., "#16A34A")
     */
    private void setStatus(String message, String hexColor) {
        labelStatus.setText(message);
        labelStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + hexColor + ";");
    }
}