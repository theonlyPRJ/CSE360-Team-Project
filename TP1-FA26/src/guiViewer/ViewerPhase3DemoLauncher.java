package guiViewer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

import database.DatabaseCurationDAO;
import entityClasses.LessonLearned;
import entityClasses.User;
import javafx.application.Application;
import javafx.stage.Stage;

/*******
 * <p> Title: ViewerPhase3DemoLauncher Class. </p>
 *
 * <p> Description: Lightweight standalone JavaFX Application launcher for verifying
 * {@link ViewViewerHome} (Viewer Phase 3 Stories 1-3 plus US-S1.3 Enhanced Search) in isolation.
 * Seeds an ephemeral in-memory H2 database with curator-approved search tags and realistic
 * lessons so developers and graders can test browsing, keyword searching, and lesson
 * exploration with zero external setup. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-30 Standalone UI Test Launcher for Viewer Phase 3
 */
public class ViewerPhase3DemoLauncher extends Application {

    private Connection demoConnection;

    /**
     * Launches the JavaFX runtime.
     *
     * @param args standard command-line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Initializes an isolated in-memory H2 database with curator-approved tags, seeds realistic
     * lessons, and launches {@link ViewViewerHome}.
     *
     * @param primaryStage primary JavaFX stage
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            demoConnection = DriverManager.getConnection(
                    "jdbc:h2:mem:viewer_phase3_demo;DB_CLOSE_DELAY=-1", "sa", "");

            // Seed Epic 1 curator-approved search tags so Viewer US-S1.3 search can be tested live
            DatabaseCurationDAO curationDAO = new DatabaseCurationDAO(demoConnection);
            curationDAO.saveApprovedTags(101, "h2, jdbc, persistence, startup-lock", "CuratorPranjal");
            curationDAO.saveApprovedTags(102, "javafx, tableview, lambda, java25-reflection", "CuratorPranjal");
            curationDAO.saveApprovedTags(103, "cwe-89, sqli, preparedstatement, security", "CuratorPranjal");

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

            List<LessonLearned> sampleLessons = Arrays.asList(l1, l2, l3);
            ViewViewerHome.displayStandaloneWindow(primaryStage, viewerUser, demoConnection, sampleLessons);
        } catch (SQLException ex) {
            System.err.println("Failed to launch Viewer Phase 3 demo: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    /**
     * Closes the ephemeral in-memory H2 connection on window close.
     */
    @Override
    public void stop() {
        if (demoConnection != null) {
            try {
                if (!demoConnection.isClosed()) {
                    demoConnection.close();
                }
            } catch (SQLException ex) {
                System.err.println("Warning closing Viewer demo H2 connection: " + ex.getMessage());
            }
        }
    }
}