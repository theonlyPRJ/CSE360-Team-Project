package guiCurator;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

import database.Database;
import entityClasses.LessonLearned;
import entityClasses.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

/*******
 * <p> Title: ViewCuratorHome Class. </p>
 * 
 * <p> Description: Unified Curator Home Page integrating Epic 1 & 2 (AI Search Tags & 
 * Lesson Refinement) and Epic 3 & 4 (Effort Statistics & Visibility Controls) into a 
 * tabbed JavaFX workspace accessible from the main login workflow. </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 */
public class ViewCuratorHome {

    private static double width = Math.max(applicationMain.FoundationsMain.WINDOW_WIDTH, 1180);
    private static double height = Math.max(applicationMain.FoundationsMain.WINDOW_HEIGHT, 840);

    private static ViewCuratorHome theView;
    private static Database theDatabase = applicationMain.FoundationsMain.database;

    protected static Stage theStage;
    protected static User theUser;
    private static Scene theViewCuratorScene;

    private ViewCuratorHome() {
    }

    /**
     * Entry point called by GUISingleRoleDispatch and ControllerMultipleRoleDispatch
     * when a user logs in or switches to the Curator role.
     */
    public static void displayCuratorHome(Stage ps, User user) {
        theStage = ps;
        theUser = user;

        if (theView == null) {
            theView = new ViewCuratorHome();
            theViewCuratorScene = theView.buildUnifiedCuratorScene();
        }

        try {
            theDatabase.getUserAccountDetails(user.getUserName());
        } catch (Exception e) {
            System.err.println("User details lookup warning: " + e.getMessage());
        }

        theStage.setTitle("CSE 360 Foundations: Curator Home Page (Epics 1–4)");
        theStage.setScene(theViewCuratorScene);
        theStage.show();
    }

    private Scene buildUnifiedCuratorScene() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #F8FAFC;");

        // 1. Top Header Bar
        HBox header = new HBox(12);
        header.setPadding(new Insets(10, 20, 10, 20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #0F172A;");

        Label lblTitle = new Label("Curator Home Page — AI Lesson Curation & Statistics");
        lblTitle.setStyle("-fx-text-fill: #FFFFFF; -fx-font-size: 16px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        String username = (theUser != null && theUser.getUserName() != null) ? theUser.getUserName() : "Curator";
        Label lblUser = new Label("User: " + username + " [Curator]");
        lblUser.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 13px;");

        Button btnUpdateAccount = new Button("Account Update");
        btnUpdateAccount.setOnAction(e -> ControllerCurator.performUpdate());

        header.getChildren().addAll(lblTitle, spacer, lblUser, btnUpdateAccount);
        root.setTop(header);

        // 2. Center TabPane hosting Epics 1-2 and Epics 3-4 Workspaces
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        List<LessonLearned> allLessons = Collections.emptyList();
        try {
            if (theDatabase != null) {
                allLessons = theDatabase.getAllLessons();
            }
        } catch (SQLException ex) {
            System.err.println("Error loading lessons for Curator tabs: " + ex.getMessage());
        }

        // Tab 1: Epics 1 & 2 (AI Tags, Enhanced Search, Clarity Diff & Audit Trail)[cite: 17]
        Tab tabEpics12 = new Tab("AI Search Tags & Refinement (Epics 1 & 2)");
        try {
            ViewCuratorRefinementPane refinementPane = new ViewCuratorRefinementPane(
                    theDatabase.getConnection(), theUser, allLessons);
            tabEpics12.setContent(refinementPane);
        } catch (SQLException ex) {
            tabEpics12.setContent(new Label("Error loading Epics 1 & 2 workspace: " + ex.getMessage()));
        }

        // Tab 2: Epics 3 & 4 (Effort Stats Merging & Visibility Controls)[cite: 18]
        Tab tabEpics34 = new Tab("Effort Statistics & Visibility (Epics 3 & 4)");
        try {
            ViewEffortStatsPane statsPane = new ViewEffortStatsPane(
                    theDatabase, theUser, allLessons);
            tabEpics34.setContent(statsPane);
        } catch (SQLException ex) {
            tabEpics34.setContent(new Label("Error loading Epics 3 & 4 workspace: " + ex.getMessage()));
        }

        tabPane.getTabs().addAll(tabEpics12, tabEpics34);
        root.setCenter(tabPane);

        // 3. Bottom Footer Bar (Logout & Quit)
        HBox footer = new HBox(15);
        footer.setPadding(new Insets(10, 20, 10, 20));
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setStyle("-fx-background-color: #E2E8F0; -fx-border-color: #CBD5E1; -fx-border-width: 1 0 0 0;");

        Button btnLogout = new Button("Logout");
        btnLogout.setPrefWidth(120);
        btnLogout.setOnAction(e -> ControllerCurator.performLogout());

        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);

        Button btnQuit = new Button("Quit");
        btnQuit.setPrefWidth(120);
        btnQuit.setOnAction(e -> ControllerCurator.performQuit());

        footer.getChildren().addAll(btnLogout, footerSpacer, btnQuit);
        root.setBottom(footer);

        return new Scene(root, width, height);
    }
}