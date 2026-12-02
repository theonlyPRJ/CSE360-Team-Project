package testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import database.DatabaseCurationDAO;
import entityClasses.LessonLearned;
import guiViewer.ModelViewerHome;

/*******
 * <p> Title: ViewerPhase3JUnitTest Class. </p>
 *
 * <p> Description: Automated JUnit 5 test suite validating all three Viewer (Phase 3) User
 * Stories from Initial User Stories V1 plus Enhanced Search Matching (US-S1.3) across
 * {@link ModelViewerHome} and {@link DatabaseCurationDAO}. Uses an isolated in-memory H2
 * database per test for 100% deterministic offline execution. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-30 TP3 Viewer Phase 3 JUnit 5 Verification Suite
 */
public class ViewerPhase3JUnitTest {

    private Connection testConnection;
    private ModelViewerHome model;

    /**
     * Initializes a fresh in-memory H2 database and populates {@link ModelViewerHome}
     * with three realistic lessons before each test.
     *
     * @throws SQLException if H2 setup fails
     */
    @BeforeEach
    void setUp() throws SQLException {
        testConnection = DriverManager.getConnection(
                "jdbc:h2:mem:viewer_p3_test_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1", "sa", "");
        model = new ModelViewerHome();

        LessonLearned l1 = new LessonLearned(101, "H2 Lock Resolution",
                "Close H2 JDBC connection on exit.", "psingh", "Database", 1000L);
        LessonLearned l2 = new LessonLearned(102, "JavaFX TableView Lambdas",
                "Avoid PropertyValueFactory in JDK 25.", "jyou", "GUI", 2000L);
        LessonLearned l3 = new LessonLearned(103, "PreparedStatement Hardening",
                "Neutralize SQL injection with placeholders.", "stiwari", "Security", 3000L);

        model.setAllLessons(Arrays.asList(l1, l2, l3));
    }

    /**
     * Closes the in-memory H2 connection after each test.
     *
     * @throws SQLException if closing the connection fails
     */
    @AfterEach
    void tearDown() throws SQLException {
        if (testConnection != null && !testConnection.isClosed()) {
            testConnection.close();
        }
    }

    /**
     * Validates Viewer Story 1: {@link ModelViewerHome#getAllLessons()} returns all lessons
     * as an unmodifiable read-only list.
     */
    @Test
    void testViewAllLessonsReturnsUnmodifiableList() {
        List<LessonLearned> all = model.getAllLessons();
        assertEquals(3, all.size());
        assertThrows(UnsupportedOperationException.class, () -> all.clear());
    }

    /**
     * Validates Viewer Story 2 and US-S1.3: {@link ModelViewerHome#searchLessons(String, String)}
     * matches title, description, and curator-approved search tags not present in the body.
     */
    @Test
    void testKeywordSearchMatchesTitleDescriptionAndApprovedTags() {
        Map<Integer, String> tags = new LinkedHashMap<>();
        tags.put(101, "h2, jdbc, persistence");
        tags.put(102, "javafx, reflection, ui");
        model.setApprovedTagsMap(tags);

        // Match via title
        assertEquals(1, model.searchLessons("TableView", "All").size());
        // Match via description
        assertEquals(1, model.searchLessons("placeholders", "All").size());
        // Match via curator-approved synonym tag ("persistence" is NOT in title/description)
        List<LessonLearned> tagMatches = model.searchLessons("persistence", "All");
        assertEquals(1, tagMatches.size());
        assertEquals(101, tagMatches.get(0).getId());
    }

    /**
     * Validates Viewer Story 2 edge cases: zero-match queries return an empty list safely
     * and blank queries restore all lessons.
     */
    @Test
    void testKeywordSearchZeroMatchesAndBlankReset() {
        List<LessonLearned> empty = model.searchLessons("NON_EXISTENT_XYZ_999", "All");
        assertTrue(empty.isEmpty());

        List<LessonLearned> reset = model.searchLessons("   ", "All");
        assertEquals(3, reset.size());
    }

    /**
     * Validates {@link ModelViewerHome#searchLessons(String, String)} combines category
     * filtering with keyword search accurately.
     */
    @Test
    void testCategoryFilterCombinedWithKeywordSearch() {
        List<LessonLearned> guiOnly = model.searchLessons("", "GUI");
        assertEquals(1, guiOnly.size());
        assertEquals(102, guiOnly.get(0).getId());

        // Keyword exists in lesson 103 (Security), so filtering by GUI must return 0
        List<LessonLearned> mismatch = model.searchLessons("PreparedStatement", "GUI");
        assertTrue(mismatch.isEmpty());
    }

    /**
     * Validates Viewer Story 3: {@link ModelViewerHome#selectLessonById(int)} allows exploring
     * a specific lesson from both the full list and a filtered search result list.
     */
    @Test
    void testExploreLessonFromFullListAndSearchResults() {
        // Explore from full list
        Optional<LessonLearned> fromFull = model.selectLessonById(102);
        assertTrue(fromFull.isPresent());
        assertEquals("JavaFX TableView Lambdas", model.getSelectedLesson().getTitle());

        // Search to narrow list, then explore matched lesson
        List<LessonLearned> matches = model.searchLessons("injection", "All");
        assertEquals(1, matches.size());
        Optional<LessonLearned> fromSearch = model.selectLessonById(matches.get(0).getId());
        assertTrue(fromSearch.isPresent());
        assertEquals(103, model.getSelectedLesson().getId());

        // Negative test: non-existent ID returns empty
        assertFalse(model.selectLessonById(999999).isPresent());
    }

    /**
     * Integration test validating H2 {@link DatabaseCurationDAO} approved tags load cleanly into
     * {@link ModelViewerHome} for enhanced Viewer search (US-S1.3).
     *
     * @throws SQLException if database operation fails
     */
    @Test
    void testControllerLoadsApprovedTagsFromH2() throws SQLException {
        DatabaseCurationDAO dao = new DatabaseCurationDAO(testConnection);
        dao.saveApprovedTags(103, "cwe-89, sqli, owasp", "CuratorPranjal");

        model.setApprovedTagsMap(dao.getAllApprovedTagsMap());
        assertEquals("cwe-89, sqli, owasp", model.getApprovedTagsForLesson(103));

        List<LessonLearned> matches = model.searchLessons("owasp", "All");
        assertEquals(1, matches.size());
        assertEquals(103, matches.get(0).getId());
    }
}