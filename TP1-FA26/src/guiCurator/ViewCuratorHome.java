package guiCurator;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import database.Database;
import entityClasses.LessonLearned;
import entityClasses.User;
import java.sql.SQLException;
import java.util.List;

/*******
 * <p> Title: ViewCuratorHome Class. </p>
 * 
 * <p> Description: Java/FX-based Curator Home Page providing lesson review, AI search tag 
 * generation (Epic 1), side-by-side lesson refinement editing (Epic 2), and locking controls. </p>
 * 
 * @author Junbo You
 */
public class ViewCuratorHome {

    private static double width = applicationMain.FoundationsMain.WINDOW_WIDTH;
    private static double height = applicationMain.FoundationsMain.WINDOW_HEIGHT;

    // Header Area
    protected static Label label_PageTitle = new Label("Curator Home Page - AI Lesson Curation");
    protected static Label label_UserDetails = new Label();
    protected static Button button_UpdateThisUser = new Button("Account Update");
    protected static Line line_Separator1 = new Line(20, 90, width - 20, 90);

    // Table View for Lessons
    protected static TableView<LessonLearned> table_Lessons = new TableView<>();
    private static ObservableList<LessonLearned> lessonData = FXCollections.observableArrayList();

    // Lesson Selection & Details Inputs
    protected static Label label_SelectedID = new Label("Selected Lesson ID: None");
    protected static TextField text_LessonID = new TextField();
    
    // Epic 1: AI Search Tags Widgets
    protected static Label label_SearchTags = new Label("Approved Search Tags (Epic 1):");
    protected static TextField text_SearchTags = new TextField();
    protected static Button button_GenerateAiTags = new Button("Generate AI Tags");
    protected static Button button_SaveTags = new Button("Save Tags");

    // Epic 2: Side-by-Side Refinement Widgets
    protected static Label label_OriginalText = new Label("Original Contributor Text:");
    protected static TextArea text_OriginalText = new TextArea();

    protected static Label label_RefinedText = new Label("AI Refined / Curator Edited Text:");
    protected static TextArea text_RefinedText = new TextArea();
    protected static Button button_SuggestAiRefinement = new Button("Suggest AI Improvements");
    protected static Button button_SaveRefinement = new Button("Save Refined Lesson");

    // Locking Controls
    protected static Button button_ToggleLock = new Button("Toggle Lesson Lock");

    // Status Banner
    protected static Label label_Status = new Label("Ready");

    // Footer Area
    protected static Line line_Separator4 = new Line(20, 600, width - 20, 600);
    protected static Button button_Logout = new Button("Logout");
    protected static Button button_Quit = new Button("Quit");

    // Framework references
    private static ViewCuratorHome theView;
    private static Database theDatabase = applicationMain.FoundationsMain.database;

    protected static Stage theStage;            
    protected static Pane theRootPane;            
    protected static User theUser;                
    private static Scene theViewCuratorScene;    

    public static void displayCuratorHome(Stage ps, User user) {
        theStage = ps;
        theUser = user;
        
        if (theView == null) {
            theView = new ViewCuratorHome();
        }
        
        try {
            theDatabase.getUserAccountDetails(user.getUserName());
        } catch (Exception e) {
            System.err.println("User details lookup warning: " + e.getMessage());
        }

        label_UserDetails.setText("User: " + theUser.getUserName() + " [Curator]");
        loadAllLessonsIntoTable();

        theStage.setTitle("CSE 360 Foundations: Curator Home Page");
        theStage.setScene(theViewCuratorScene);
        theStage.show();
    }

    private ViewCuratorHome() {
        theRootPane = new Pane();
        theViewCuratorScene = new Scene(theRootPane, width, height);
        
        // Header Setup
        setupLabelUI(label_PageTitle, "Arial", 24, width, Pos.CENTER, 0, 10);
        setupLabelUI(label_UserDetails, "Arial", 16, 300, Pos.BASELINE_LEFT, 20, 55);
        setupButtonUI(button_UpdateThisUser, "Dialog", 14, 150, Pos.CENTER, width - 180, 50);
        button_UpdateThisUser.setOnAction(event -> ControllerCurator.performUpdate());

        // Left Side: Table of All Lessons
        table_Lessons.setLayoutX(20);
        table_Lessons.setLayoutY(110);
        table_Lessons.setPrefWidth(340);
        table_Lessons.setPrefHeight(470);

        TableColumn<LessonLearned, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(cellData -> new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().getId()).asObject());
        colId.setPrefWidth(40);

        TableColumn<LessonLearned, String> colTitle = new TableColumn<>("Title");
        colTitle.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getTitle()));
        colTitle.setPrefWidth(160);

        TableColumn<LessonLearned, String> colAuthor = new TableColumn<>("Author");
        colAuthor.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getAuthor()));
        colAuthor.setPrefWidth(135);

        table_Lessons.getColumns().clear();
        table_Lessons.getColumns().addAll(colId, colTitle, colAuthor);
        table_Lessons.setItems(lessonData);

        // Right Side: Curation & AI Workspace (Epic 1 & Epic 2)
        double rightX = 380;

        // Epic 1: Search Tags Panel
        setupLabelUI(label_SearchTags, "Dialog", 12, 350, Pos.BASELINE_LEFT, rightX, 105);
        text_SearchTags.setLayoutX(rightX);
        text_SearchTags.setLayoutY(125);
        text_SearchTags.setMinWidth(380);
        text_SearchTags.setPromptText("Comma-separated AI tags (e.g. java, database, exception)");

        setupButtonUI(button_GenerateAiTags, "Dialog", 12, 180, Pos.CENTER, rightX, 158);
        button_GenerateAiTags.setOnAction(e -> ControllerCurator.performGenerateAiTags());

        setupButtonUI(button_SaveTags, "Dialog", 12, 180, Pos.CENTER, rightX + 195, 158);
        button_SaveTags.setOnAction(e -> ControllerCurator.performSaveTags());

        // Epic 2: Side-by-Side Refinement Panel
        setupLabelUI(label_OriginalText, "Dialog", 12, 180, Pos.BASELINE_LEFT, rightX, 195);
        text_OriginalText.setLayoutX(rightX);
        text_OriginalText.setLayoutY(215);
        text_OriginalText.setPrefWidth(185);
        text_OriginalText.setPrefRowCount(5);
        text_OriginalText.setWrapText(true);
        text_OriginalText.setEditable(false);

        setupLabelUI(label_RefinedText, "Dialog", 12, 190, Pos.BASELINE_LEFT, rightX + 195, 195);
        text_RefinedText.setLayoutX(rightX + 195);
        text_RefinedText.setLayoutY(215);
        text_RefinedText.setPrefWidth(185);
        text_RefinedText.setPrefRowCount(5);
        text_RefinedText.setWrapText(true);

        setupButtonUI(button_SuggestAiRefinement, "Dialog", 12, 180, Pos.CENTER, rightX, 335);
        button_SuggestAiRefinement.setOnAction(e -> ControllerCurator.performSuggestAiRefinement());

        setupButtonUI(button_SaveRefinement, "Dialog", 12, 180, Pos.CENTER, rightX + 195, 335);
        button_SaveRefinement.setOnAction(e -> ControllerCurator.performSaveRefinement());

        // Locking & Status
        setupButtonUI(button_ToggleLock, "Dialog", 12, 180, Pos.CENTER, rightX, 380);
        button_ToggleLock.setOnAction(e -> ControllerCurator.performToggleLock());

        setupLabelUI(label_Status, "Dialog", 12, 400, Pos.BASELINE_LEFT, rightX, 420);
        label_Status.setStyle("-fx-text-fill: #0044cc; -fx-font-weight: bold;");

        // Table Row Selection Listener
        table_Lessons.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                text_SearchTags.setText(selected.getSearchTags());
                text_OriginalText.setText(selected.getDescription());
                text_RefinedText.setText(selected.getRefinedContent() != null && !selected.getRefinedContent().isEmpty() ? 
                                        selected.getRefinedContent() : selected.getDescription());
                label_SelectedID.setText("Selected ID: " + selected.getId());
            }
        });

        // Footer Actions
        setupButtonUI(button_Logout, "Dialog", 16, 220, Pos.CENTER, 40, 610);
        button_Logout.setOnAction(event -> ControllerCurator.performLogout());
        
        setupButtonUI(button_Quit, "Dialog", 16, 220, Pos.CENTER, width - 260, 610);
        button_Quit.setOnAction(event -> ControllerCurator.performQuit());

        // Add to Root Pane
        theRootPane.getChildren().addAll(
            label_PageTitle, label_UserDetails, button_UpdateThisUser, line_Separator1,
            table_Lessons, label_SearchTags, text_SearchTags, button_GenerateAiTags, button_SaveTags,
            label_OriginalText, label_RefinedText, text_OriginalText, text_RefinedText,
            button_SuggestAiRefinement, button_SaveRefinement, button_ToggleLock,
            label_Status, line_Separator4, button_Logout, button_Quit
        );
    }

    protected static void loadAllLessonsIntoTable() {
        try {
            lessonData.clear();
            List<LessonLearned> list = theDatabase.getAllLessons();
            if (list != null) {
                lessonData.addAll(list);
            }
        } catch (SQLException e) {
            System.err.println("Error loading lessons for curator: " + e.getMessage());
        }
    }

    private static void setupLabelUI(Label l, String ff, double f, double w, Pos p, double x, double y) {
        l.setFont(Font.font(ff, f));
        l.setMinWidth(w);
        l.setAlignment(p);
        l.setLayoutX(x);
        l.setLayoutY(y);        
    }

    private static void setupButtonUI(Button b, String ff, double f, double w, Pos p, double x, double y) {
        b.setFont(Font.font(ff, f));
        b.setMinWidth(w);
        b.setAlignment(p);
        b.setLayoutX(x);
        b.setLayoutY(y);        
    }
}