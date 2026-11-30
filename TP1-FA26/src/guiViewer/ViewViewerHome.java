package guiViewer;

import java.sql.Connection;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import database.Database;
import entityClasses.LessonLearned;
import entityClasses.User;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/*******
 * <p> Title: ViewViewerHome Class. </p>
 *
 * <p> Description: JavaFX Graphical User Interface for the Phase 3 Lessons-Learned Viewer role.
 * Implements all three Viewer Phase 3 User Stories plus Epic 1 Enhanced Search (US-S1.3):
 * 1) View a list of all lessons learned.
 * 2) Perform keyword search (matching title, description, category, and curator-approved tags)
 *    to receive a list of matches.
 * 3) Explore any specific lesson learned in full read-only detail from either the full list
 *    or a filtered search result list. </p>
 *
 * <p> Architectural Pattern: Singleton View Layer in Foundations MVC. Delegates all data
 * loading, searching, and navigation actions to {@link ControllerViewerHome}. </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Search and exploration logic validated
 * by {@code testing.ViewerPhase3JUnitTest}; live interactive UI exploration validated by
 * Manual Test MT-05 in {@code Manual Tests.pdf}. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 2.00    2026-11-30 TP3 Viewer Phase 3 Complete GUI
 */
public class ViewViewerHome {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    /** Singleton cached instance per Foundations MVC convention. */
    private static ViewViewerHome theView = null;

    private Stage theStage;
    private User theUser;
    private Database theDatabase;
    private final ModelViewerHome model = new ModelViewerHome();
    private final ObservableList<LessonLearned> tableItems = FXCollections.observableArrayList();

    // Top Search Controls
    private final TextField textKeyword = new TextField();
    private final ComboBox<String> comboCategory = new ComboBox<>();
    private final TableView<LessonLearned> tableLessons = new TableView<>();
    private final Label labelStatus = new Label();

    // Right Read-Only Lesson Explorer Panel
    private final Label labelDetailTitle = new Label("Select a lesson from the list to explore its details.");
    private final Label labelDetailMeta = new Label("");
    private final Label labelDetailBadges = new Label("");
    private final Label labelDetailTags = new Label("");
    private final TextArea areaDetailDescription = new TextArea();
    private final TextArea areaDetailExperience = new TextArea();

    /**
     * Private constructor enforcing singleton pattern.
     */
    private ViewViewerHome() {
    }

    /**
     * Standard Foundations navigation entry point called by {@code GUISingleRoleDispatch} and
     * {@code ControllerMultipleRoleDispatch} when a Viewer logs in.
     *
     * @param ps active primary JavaFX stage
     * @param user authenticated Viewer user
     */
    public static void displayViewerHome(Stage ps, User user) {
        if (theView == null) {
            theView = new ViewViewerHome();
        }
        theView.theStage = ps;
        theView.theUser = user;
        try {
            theView.theDatabase = applicationMain.FoundationsMain.database;
        } catch (Exception ex) {
            System.err.println("Notice: FoundationsMain.database unavailable: " + ex.getMessage());
            theView.theDatabase = null;
        }

        List<LessonLearned> loaded = ControllerViewerHome.performLoadAllLessons(theView.theDatabase, theView.model);
        theView.buildAndShowScene(ps, loaded);
    }

    /**
     * Standalone entry point allowing isolated testing and grading verification with pre-seeded
     * lessons and an in-memory H2 connection for curator-approved tags (US-S1.3).
     *
     * @param ps target JavaFX stage
     * @param user sample Viewer user
     * @param connection optional JDBC connection containing {@code lessonSearchTags}
     * @param seedLessons initial list of lessons to display
     */
    public static void displayStandaloneWindow(Stage ps, User user, Connection connection,
                                               List<LessonLearned> seedLessons) {
        if (theView == null) {
            theView = new ViewViewerHome();
        }
        theView.theStage = ps;
        theView.theUser = user;
        theView.theDatabase = null;
        theView.model.setAllLessons(seedLessons);
        ControllerViewerHome.performLoadApprovedTags(connection, theView.model);
        theView.buildAndShowScene(ps, theView.model.getAllLessons());
    }

    /**
     * Builds the full Viewer split-pane layout and renders it on the target Stage.
     *
     * @param stage target JavaFX stage
     * @param initialLessons lessons to populate in the TableView
     */
    private void buildAndShowScene(Stage stage, List<LessonLearned> initialLessons) {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #F8FAFC;");

        root.setTop(buildHeaderBar(stage));

        HBox workspace = new HBox(14);
        workspace.setPadding(new Insets(14));
        VBox leftListPane = buildLeftSearchAndListPane();
        VBox rightDetailPane = buildRightExplorerPane();

        HBox.setHgrow(leftListPane, Priority.ALWAYS);
        HBox.setHgrow(rightDetailPane, Priority.ALWAYS);
        workspace.getChildren().addAll(leftListPane, rightDetailPane);
        root.setCenter(workspace);

        tableItems.setAll(initialLessons);
        clearDetailExplorer();
        setStatus("Showing all " + tableItems.size() + " lessons learned. Click any row to explore.", "#1D4ED8");

        Scene scene = new Scene(root, 1180, 720);
        stage.setTitle("Lessons Learned System — Viewer Home (Phase 3)");
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Builds the top banner displaying Viewer identity and standard Foundations Logout/Quit buttons.
     *
     * @param stage active stage for logout navigation
     * @return configured header HBox
     */
    private HBox buildHeaderBar(Stage stage) {
        HBox header = new HBox(14);
        header.setPadding(new Insets(12, 20, 12, 20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #0F172A;");

        Label lblTitle = new Label("Lessons Learned System | Viewer Explorer (Phase 3)");
        lblTitle.setStyle("-fx-text-fill: #FFFFFF; -fx-font-size: 16px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        String username = (theUser != null && theUser.getUserName() != null) ? theUser.getUserName() : "Viewer";
        Label lblUser = new Label("Viewer: " + username);
        lblUser.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 13px;");

        Button btnLogout = new Button("Log Out");
        btnLogout.setStyle("-fx-background-color: #334155; -fx-text-fill: white; -fx-font-weight: bold;");
        btnLogout.setOnAction(e -> {
            try {
                ControllerViewerHome.performLogout(stage);
            } catch (Exception ex) {
                setStatus("Logout unavailable in standalone preview mode.", "#D97706");
            }
        });

        Button btnQuit = new Button("Quit");
        btnQuit.setStyle("-fx-background-color: #DC2626; -fx-text-fill: white; -fx-font-weight: bold;");
        btnQuit.setOnAction(e -> ControllerViewerHome.performQuit());

        header.getChildren().addAll(lblTitle, spacer, lblUser, btnLogout, btnQuit);
        return header;
    }

    /**
     * Builds the left pane containing the keyword/category search bar and the lessons TableView
     * (Viewer Stories 1 and 2 + US-S1.3).
     *
     * @return configured VBox
     */
    private VBox buildLeftSearchAndListPane() {
        VBox pane = new VBox(10);
        pane.setPrefWidth(620);
        pane.setPadding(new Insets(12));
        pane.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 6;");

        Label lblHeading = new Label("Browse & Search Lessons Learned");
        lblHeading.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        textKeyword.setPromptText("Search keyword (title, description, or curator tags)...");
        HBox.setHgrow(textKeyword, Priority.ALWAYS);
        textKeyword.setOnAction(e -> handleSearch());

        comboCategory.setItems(FXCollections.observableArrayList(
                "All", "Architecture", "Database", "GUI", "Security", "Testing", "General"));
        comboCategory.setValue("All");

        Button btnSearch = new Button("Search");
        btnSearch.setStyle("-fx-background-color: #0284C7; -fx-text-fill: white; -fx-font-weight: bold;");
        btnSearch.setOnAction(e -> handleSearch());

        Button btnViewAll = new Button("View All");
        btnViewAll.setStyle("-fx-background-color: #475569; -fx-text-fill: white;");
        btnViewAll.setOnAction(e -> handleViewAll());

        HBox searchBar = new HBox(8, textKeyword, comboCategory, btnSearch, btnViewAll);
        searchBar.setAlignment(Pos.CENTER_LEFT);

        // WHY: Use direct property lambdas instead of PropertyValueFactory to avoid Java 25
        // modular reflection issues, and individual add() calls to avoid generic varargs warnings.
        TableColumn<LessonLearned, Integer> colId = new TableColumn<>("ID");
        colId.setPrefWidth(50);
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getId()).asObject());

        TableColumn<LessonLearned, String> colTitle = new TableColumn<>("Title");
        colTitle.setPrefWidth(225);
        colTitle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTitle()));

        TableColumn<LessonLearned, String> colCategory = new TableColumn<>("Category");
        colCategory.setPrefWidth(100);
        colCategory.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));

        TableColumn<LessonLearned, String> colAuthor = new TableColumn<>("Author");
        colAuthor.setPrefWidth(95);
        colAuthor.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAuthor()));

        TableColumn<LessonLearned, String> colStatus = new TableColumn<>("Verified");
        colStatus.setPrefWidth(90);
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().isVerified() ? "Verified" : "Standard"));

        tableLessons.getColumns().clear();
        tableLessons.getColumns().add(colId);
        tableLessons.getColumns().add(colTitle);
        tableLessons.getColumns().add(colCategory);
        tableLessons.getColumns().add(colAuthor);
        tableLessons.getColumns().add(colStatus);
        tableLessons.setItems(tableItems);
        VBox.setVgrow(tableLessons, Priority.ALWAYS);

        // Viewer Story 3: Clicking any row from either the full list or search matches explores it
        tableLessons.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                ControllerViewerHome.performExploreLesson(model, newVal.getId())
                        .ifPresent(this::renderLessonDetail);
            }
        });

        labelStatus.setWrapText(true);
        labelStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1D4ED8;");

        pane.getChildren().addAll(lblHeading, searchBar, tableLessons, labelStatus);
        return pane;
    }

    /**
     * Builds the right read-only Lesson Explorer panel (Viewer Story 3).
     *
     * @return configured VBox
     */
    private VBox buildRightExplorerPane() {
        VBox pane = new VBox(10);
        pane.setPrefWidth(510);
        pane.setPadding(new Insets(14));
        pane.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 6;");

        Label lblHeading = new Label("Lesson Learned Explorer (Read-Only Detail View)");
        lblHeading.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        labelDetailTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        labelDetailTitle.setWrapText(true);

        labelDetailMeta.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        labelDetailMeta.setWrapText(true);

        labelDetailBadges.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0D9488;");
        labelDetailBadges.setWrapText(true);

        labelDetailTags.setStyle("-fx-font-size: 12px; -fx-text-fill: #2563EB;");
        labelDetailTags.setWrapText(true);

        areaDetailDescription.setEditable(false);
        areaDetailDescription.setWrapText(true);
        areaDetailDescription.setPrefRowCount(8);
        areaDetailDescription.setStyle("-fx-control-inner-background: #F8FAFC;");
        VBox.setVgrow(areaDetailDescription, Priority.ALWAYS);

        areaDetailExperience.setEditable(false);
        areaDetailExperience.setWrapText(true);
        areaDetailExperience.setPrefRowCount(4);
        areaDetailExperience.setStyle("-fx-control-inner-background: #F8FAFC;");

        pane.getChildren().addAll(
                lblHeading,
                labelDetailTitle,
                labelDetailMeta,
                labelDetailBadges,
                labelDetailTags,
                new Label("Full Lesson Description:"),
                areaDetailDescription,
                new Label("Experience & Effort Context:"),
                areaDetailExperience
        );
        return pane;
    }

    /**
     * Handles keyword and category search button clicks (Viewer Story 2 and US-S1.3).
     */
    private void handleSearch() {
        String keyword = textKeyword.getText();
        String category = comboCategory.getValue();
        List<LessonLearned> matches = ControllerViewerHome.performKeywordSearch(model, keyword, category);
        tableItems.setAll(matches);
        clearDetailExplorer();

        if (matches.isEmpty()) {
            setStatus("No matching lessons found for \"" + keyword.trim() + "\" in category " + category + ".", "#D97706");
        } else {
            setStatus("Found " + matches.size() + " matching lesson(s). Select any match to explore details.", "#16A34A");
        }
    }

    /**
     * Resets search filters and reloads the full list of lessons learned (Viewer Story 1).
     */
    private void handleViewAll() {
        textKeyword.clear();
        comboCategory.setValue("All");
        if (theDatabase != null) {
            ControllerViewerHome.performLoadAllLessons(theDatabase, model);
        }
        List<LessonLearned> all = ControllerViewerHome.performResetToAll(model);
        tableItems.setAll(all);
        clearDetailExplorer();
        setStatus("Showing all " + all.size() + " lessons learned.", "#1D4ED8");
    }

    /**
     * Populates the right-hand read-only detail explorer with the selected lesson (Viewer Story 3).
     *
     * @param lesson selected LessonLearned entity
     */
    private void renderLessonDetail(LessonLearned lesson) {
        labelDetailTitle.setText("#" + lesson.getId() + " — " + lesson.getTitle());

        String formattedDate = DATE_FMT.format(Instant.ofEpochMilli(lesson.getCreatedAt()));
        labelDetailMeta.setText("Category: " + lesson.getCategory()
                + "   |   Author: " + lesson.getAuthor()
                + "   |   Created: " + formattedDate);

        String verifiedText = lesson.isVerified() ? "Staff Verified" : "Unverified";
        String lockText = lesson.isLocked() ? "Locked" : "Open";
        labelDetailBadges.setText("Status: " + verifiedText
                + "   |   Governance: " + lockText
                + "   |   Endorsements: " + lesson.getEndorsementCount());

        String tags = model.getApprovedTagsForLesson(lesson.getId());
        labelDetailTags.setText("Curator Search Tags: " + (tags.isEmpty() ? "(none assigned)" : tags));

        areaDetailDescription.setText(lesson.getDescription() != null ? lesson.getDescription() : "");

        StringBuilder exp = new StringBuilder();
        exp.append("Time Spent: ").append(lesson.getTimeSpentMinutes()).append(" minutes\n");
        exp.append("Team Effort: ")
                .append(lesson.getTeamEffort() != null && !lesson.getTeamEffort().isEmpty()
                        ? lesson.getTeamEffort() : "(not recorded)")
                .append("\n");
        exp.append("Experience Notes: ")
                .append(lesson.getExperienceDetails() != null && !lesson.getExperienceDetails().isEmpty()
                        ? lesson.getExperienceDetails() : "(not recorded)");
        areaDetailExperience.setText(exp.toString());

        setStatus("Exploring Lesson #" + lesson.getId() + ": " + lesson.getTitle(), "#0D9488");
    }

    /**
     * Clears the right-hand detail explorer when no row is selected.
     */
    private void clearDetailExplorer() {
        labelDetailTitle.setText("Select a lesson from the list to explore its details.");
        labelDetailMeta.setText("");
        labelDetailBadges.setText("");
        labelDetailTags.setText("");
        areaDetailDescription.clear();
        areaDetailExperience.clear();
    }

    /**
     * Updates the status label message and color.
     *
     * @param message status text
     * @param hexColor CSS hex color string
     */
    private void setStatus(String message, String hexColor) {
        labelStatus.setText(message);
        labelStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + hexColor + ";");
    }
}