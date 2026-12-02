package guiViewer;

import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import database.Database;
import entityClasses.LessonLearned;
import javafx.stage.Stage;

/*******
 * <p> Title: ControllerViewerHome Class. </p>
 *
 * <p> Description: Non-instantiable MVC Controller coordinating all Phase 3 Viewer actions
 * from {@link ViewViewerHome}. Handles loading all lessons learned, loading curator-approved
 * search tags, executing enhanced keyword/category searches, exploring selected lessons, and
 * standard Foundations session navigation (logout and quit). </p>
 *
 * <p> Architectural Pattern: Foundations MVC Controller (private constructor, protected static
 * methods) keeping UI views decoupled from database persistence and search logic. </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Validated by JUnit 5 test suite
 * {@code testing.ViewerPhase3JUnitTest} ({@code testControllerSearchAndExploreWorkflow} and
 * {@code testControllerLoadsApprovedTagsFromH2}) and Manual Test MT-05 in {@code Manual Tests.pdf}. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh, Junbo You
 * @version 3.00    2026-11-30 TP3 Viewer Phase 3 MVC Controller
 */
public class ControllerViewerHome {

    /** Private constructor enforcing non-instantiable Foundations controller pattern. */
    private ControllerViewerHome() {
    }

    /**
     * Loads all persistent lessons from the shared Foundations {@link Database} into the
     * Viewer model (Viewer Story 1).
     *
     * <p> WHY: Catches SQLException defensively and preserves any existing model data so a
     * transient database issue never crashes the JavaFX Application Thread. </p>
     *
     * @param db shared Foundations Database instance (may be null in standalone demo mode)
     * @param model active ModelViewerHome instance
     * @return unmodifiable list of all loaded lessons
     */
    protected static List<LessonLearned> performLoadAllLessons(Database db, ModelViewerHome model) {
        if (model == null) {
            return Collections.emptyList();
        }
        if (db != null) {
            try {
                List<LessonLearned> rows = db.getAllLessons();
                model.setAllLessons(rows);
            } catch (SQLException ex) {
                System.err.println("Viewer load lessons error: " + ex.getMessage());
            }
        }
        return model.getAllLessons();
    }

    /**
     * Loads curator-approved search tags directly from the {@link Database} into the Viewer model
     * so Viewer keyword searches honor Epic 1 enhanced search matching (US-S1.3).
     *
     * <p> Validated by: {@code ViewerPhase3JUnitTest.testControllerLoadsApprovedTagsFromH2()}. </p>
     *
     * @param db active Database instance (may be null if tags are not yet persisted)
     * @param model active ModelViewerHome instance
     */
    protected static void performLoadApprovedTags(Database db, ModelViewerHome model) {
        if (db == null || model == null) {
            return;
        }
        try {
            Map<Integer, String> tagsMap = new LinkedHashMap<>();
            List<LessonLearned> lessons = db.getAllLessons();
            for (LessonLearned lesson : lessons) {
                if (lesson.getSearchTags() != null) {
                    tagsMap.put(lesson.getId(), lesson.getSearchTags());
                }
            }
            model.setApprovedTagsMap(tagsMap);
        } catch (SQLException ex) {
            System.err.println("Viewer load approved tags error: " + ex.getMessage());
        }
    }

    /**
     * Executes a keyword and optional category search via {@link ModelViewerHome} (Viewer Story 2
     * and US-S1.3).
     *
     * <p> Validated by: {@code ViewerPhase3JUnitTest.testControllerSearchAndExploreWorkflow()}. </p>
     *
     * @param model active ModelViewerHome instance
     * @param keyword search keyword entered by the viewer
     * @param category selected category filter ("All" for all categories)
     * @return unmodifiable list of matching LessonLearned records
     */
    protected static List<LessonLearned> performKeywordSearch(ModelViewerHome model, String keyword, String category) {
        if (model == null) {
            return Collections.emptyList();
        }
        return model.searchLessons(keyword, category);
    }

    /**
     * Resets all active search filters and returns the complete list of all lessons learned.
     *
     * @param model active ModelViewerHome instance
     * @return unmodifiable list of all LessonLearned records
     */
    protected static List<LessonLearned> performResetToAll(ModelViewerHome model) {
        if (model == null) {
            return Collections.emptyList();
        }
        return model.searchLessons("", "All");
    }

    /**
     * Selects a specific lesson by ID for full read-only exploration (Viewer Story 3).
     *
     * <p> Validated by: {@code ViewerPhase3JUnitTest.testControllerSearchAndExploreWorkflow()}. </p>
     *
     * @param model active ModelViewerHome instance
     * @param lessonId primary key ID of the lesson to explore
     * @return Optional containing the selected LessonLearned, or Optional.empty()
     */
    protected static Optional<LessonLearned> performExploreLesson(ModelViewerHome model, int lessonId) {
        if (model == null || lessonId <= 0) {
            return Optional.empty();
        }
        return model.selectLessonById(lessonId);
    }

    /**
     * Logs the current Viewer out and returns to the Foundations Login screen.
     *
     * @param theStage active JavaFX stage
     */
    protected static void performLogout(Stage theStage) {
        guiUserLogin.ViewUserLogin.displayUserLogin(theStage);
    }

    /**
     * Terminates the application cleanly.
     */
    protected static void performQuit() {
        System.exit(0);
    }
}