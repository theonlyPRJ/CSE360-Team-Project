package guiViewer;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

import database.Database;
import entityClasses.LessonLearned;
import entityClasses.User;
import javafx.application.Application;
import javafx.stage.Stage;

/*******
 * <p> Title: ViewerPhase3DemoLauncher Class. </p>
 *
 * <p> Description: Lightweight standalone JavaFX Application launcher for verifying
 * {@link ViewViewerHome} (Viewer Phase 3 Stories 1-3 plus US-S1.3 Enhanced Search) in isolation.
 * Seeds an in-memory database with curator-approved search tags and realistic
 * lessons so developers and graders can test browsing, keyword searching, and lesson
 * exploration with zero external setup. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 2.00    2026-12-01 Standalone UI Test Launcher for Viewer Phase 3
 */
public class ViewerPhase3DemoLauncher extends Application {

    private Database demoDatabase;

    /**
     * Launches the JavaFX runtime.
     *
     * @param args standard command-line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Initializes an isolated database instance, seeds realistic lessons with search tags,
     * and launches {@link ViewViewerHome}.
     *
     * @param primaryStage primary JavaFX stage
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            demoDatabase = new Database();
            demoDatabase.connectToDatabase();

            User viewerUser = new User(
                    "ViewerStudent", "ValidPass1!", "Alex", "", "Morgan",
                    "Alex", "amorgan@asu.edu", false, false, true
            );

            LessonLearned l1 = new LessonLearned(
                    101, "Database: H2 Startup Lock Resolution",
                    "[Context - Database] H2 threw a file lock error during repeated local runs.\n"
                            + "[Root Cause] Previous JVM session exited without closing Connection.\n"
                            + "[Resolution] Always close JDBC Connection inside Application.stop().",
                    "psingh", "Database", System.currentTimeMillis());
            l1.setTimeSpentMinutes(45);
            l1.setTeamEffort("Paired debugging of H2 lifecycle");
            l1.setExperienceDetails("Verified clean shutdown across Windows and macOS.");
            l1.setVerified(true);
            l1.setEndorsementCount(4);

            LessonLearned l2 = new LessonLearned(
                    102, "GUI: JavaFX TableView Blank Rows in Java 25",
                    "[Context - GUI] TableView rows rendered blank cells under JDK 25.\n"
                            + "[Root Cause] PropertyValueFactory reflection is blocked across module boundaries.\n"
                            + "[Resolution] Use direct SimpleStringProperty / SimpleIntegerProperty lambdas.",
                    "jyou", "GUI", System.currentTimeMillis());
            l2.setTimeSpentMinutes(60);
            l2.setTeamEffort("Refactored all TableViews to lambda bindings");
            l2.setExperienceDetails("Zero reflection errors after switching to property lambdas.");
            l2.setVerified(true);
            l2.setLocked(true);
            l2.setEndorsementCount(6);

            LessonLearned l3 = new LessonLearned(
                    103, "Security: Preventing SQL Injection in DAO Queries",
                    "[Context - Security] Audited legacy SQL methods for CWE-89 vulnerabilities.\n"
                            + "[Root Cause] Raw Statement string concatenation allowed quote breakout.\n"
                            + "[Resolution] Migrated every query to parameterized PreparedStatement placeholders.",
                    "stiwari", "Security", System.currentTimeMillis());
            l3.setTimeSpentMinutes(90);
            l3.setTeamEffort("Full Database.java and DAO security audit");
            l3.setExperienceDetails("Validated with JUnit SQLi negative test payloads.");
            l3.setVerified(true);
            l3.setEndorsementCount(5);

            // Save lessons and assign search tags directly through the Database instance
            demoDatabase.createLesson(l1);
            demoDatabase.updateLessonCuratorAIFields(l1.getId(), "h2, jdbc, persistence, startup-lock", "");

            demoDatabase.createLesson(l2);
            demoDatabase.updateLessonCuratorAIFields(l2.getId(), "javafx, tableview, lambda, java25-reflection", "");

            demoDatabase.createLesson(l3);
            demoDatabase.updateLessonCuratorAIFields(l3.getId(), "cwe-89, sqli, preparedstatement, security", "");

            List<LessonLearned> sampleLessons = demoDatabase.getAllLessons();
            ViewViewerHome.displayStandaloneWindow(primaryStage, viewerUser, demoDatabase, sampleLessons);
        } catch (SQLException ex) {
            System.err.println("Failed to launch Viewer Phase 3 demo: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    /**
     * Closes the database connection on window close.
     */
    @Override
    public void stop() {
        if (demoDatabase != null) {
            demoDatabase.closeConnection();
        }
    }
}