package guiCurator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

import entityClasses.LessonLearned;
import entityClasses.User;
import javafx.application.Application;
import javafx.stage.Stage;

/*******
 * <p> Title: CuratorEpics12DemoLauncher Class. </p>
 *
 * <p> Description: Lightweight standalone JavaFX Application launcher for verifying
 * {@link ViewCuratorRefinementPane} (TP3 Curator Epics 1 and 2) in isolation. Uses an
 * ephemeral in-memory H2 database seeded with realistic lessons so both developers and
 * graders can test tag generation, enhanced search, clarity refinement, and audit trails
 * with zero external dependencies or API keys. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-29 Standalone UI Test Launcher for Epics 1 and 2
 */
public class CuratorEpics12DemoLauncher extends Application {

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
     * Initializes an isolated in-memory H2 database, seeds realistic sample lessons,
     * and opens {@link ViewCuratorRefinementPane}.
     *
     * @param primaryStage primary JavaFX window
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            // WHY: Use an ephemeral in-memory H2 DB so standalone grading runs never corrupt
            // the team's persistent ~/FoundationDatabase file.
            demoConnection = DriverManager.getConnection(
                    "jdbc:h2:mem:epics12_ui_demo;DB_CLOSE_DELAY=-1", "sa", "");

            User curatorUser = new User(
                    "CuratorPranjal", "ValidPass1!", "Pranjal", "", "Singh",
                    "Pranjal", "psingh@asu.edu", true, false, false
            );

            List<LessonLearned> sampleLessons = Arrays.asList(
                    new LessonLearned(101, "h2 crash on startup",
                            "It broke on launch and didn't work with SQL queries.",
                            "psingh", "Database", System.currentTimeMillis()),
                    new LessonLearned(102, "JavaFX TableView blank rows",
                            "During TP2 testing, the TableView rendered empty cells because Java 25 blocked reflection.",
                            "jyou", "GUI", System.currentTimeMillis()),
                    new LessonLearned(103, "PreparedStatement SQLi Prevention",
                            "Replaced raw Statement concatenation with PreparedStatement placeholders to prevent injection.",
                            "stiwari", "Security", System.currentTimeMillis())
            );

            ViewCuratorRefinementPane.displayStandaloneWindow(
                    primaryStage, demoConnection, curatorUser, sampleLessons);
        } catch (SQLException ex) {
            System.err.println("Failed to launch Epics 1 & 2 standalone demo: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    /**
     * Closes the ephemeral in-memory H2 connection on window exit.
     */
    @Override
    public void stop() {
        if (demoConnection != null) {
            try {
                if (!demoConnection.isClosed()) {
                    demoConnection.close();
                }
            } catch (SQLException ex) {
                System.err.println("Warning closing demo H2 connection: " + ex.getMessage());
            }
        }
    }
}