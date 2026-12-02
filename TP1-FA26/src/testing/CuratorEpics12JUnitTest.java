package testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import database.DatabaseCurationDAO;
import entityClasses.CuratorAIService;
import entityClasses.CuratorAIService.RefinementAuditRecord;
import entityClasses.LessonLearned;

/*******
 * <p> Title: CuratorEpics12JUnitTest Class. </p>
 *
 * <p> Description: Automated JUnit 5 test suite validating TP3 Curator Epic 1 (US-S1.1,
 * US-S1.2, US-S1.3) and Curator Epic 2 (US-S2.1, US-S2.2) across {@link CuratorAIService}
 * and {@link DatabaseCurationDAO}. Runs against an isolated in-memory H2 database per test
 * method so results are 100% deterministic and offline-safe. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-29 TP3 Epic 1 and Epic 2 JUnit 5 Verification Suite
 */
public class CuratorEpics12JUnitTest {

    private Connection testConnection;
    private DatabaseCurationDAO curationDAO;

    /**
     * Opens a fresh in-memory H2 database before each test method.
     *
     * @throws SQLException if H2 initialization fails
     */
    @BeforeEach
    void setUp() throws SQLException {
        testConnection = DriverManager.getConnection(
                "jdbc:h2:mem:curator_epics12_test_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1", "sa", "");
        curationDAO = new DatabaseCurationDAO(testConnection);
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
     * Validates {@link CuratorAIService#extractSuggestedTags(LessonLearned)} extracts
     * technical keywords and expands domain synonyms (US-S1.1).
     */
    @Test
    void testExtractSuggestedTagsAndSynonyms() {
        LessonLearned lesson = new LessonLearned(
                101, "H2 Lock Error", "Fixing H2 lock exception during JDBC startup.",
                "psingh", "Database", System.currentTimeMillis());

        List<String> tags = CuratorAIService.extractSuggestedTags(lesson);
        assertTrue(tags.contains("database"));
        assertTrue(tags.contains("h2"));
        assertTrue(tags.contains("sql"), "Expected synonym 'sql' from H2/Database expansion.");
        assertTrue(tags.contains("jdbc"), "Expected synonym 'jdbc' from H2/Database expansion.");
        assertTrue(CuratorAIService.extractSuggestedTags(null).isEmpty());
    }

    /**
     * Validates {@link CuratorAIService#normalizeTagList(String)} trims, lowercases, and
     * deduplicates curator-edited tag strings (US-S1.2).
     */
    @Test
    void testNormalizeTagListDeduplicatesAndCleans() {
        String cleaned = CuratorAIService.normalizeTagList("  JavaFX , gui, JAVAFX,  , TableView ");
        assertEquals("javafx, gui, tableview", cleaned);
        assertEquals("", CuratorAIService.normalizeTagList("   "));
        assertEquals("", CuratorAIService.normalizeTagList(null));
    }

    /**
     * Validates {@link CuratorAIService#matchesEnhancedSearch(LessonLearned, String, String)}
     * discovers lessons via curator-approved synonym tags not present in body text (US-S1.3).
     */
    @Test
    void testEnhancedSearchMatchesApprovedTags() {
        LessonLearned lesson = new LessonLearned(
                102, "Startup Fault", "Application closed unexpectedly on launch.",
                "psingh", "Database", System.currentTimeMillis());

        // Word "persistence" is NOT in title or description, only in approved tags
        assertFalse(CuratorAIService.matchesEnhancedSearch(lesson, "", "persistence"));
        assertTrue(CuratorAIService.matchesEnhancedSearch(lesson, "h2, jdbc, persistence", "persistence"));
        assertTrue(CuratorAIService.matchesEnhancedSearch(lesson, "", "Startup"));
        assertTrue(CuratorAIService.matchesEnhancedSearch(lesson, "", ""));
        assertFalse(CuratorAIService.matchesEnhancedSearch(null, "h2", "h2"));
    }

    /**
     * Validates {@link CuratorAIService#analyzeClarity(LessonLearned)} flags missing
     * Context/Root Cause/Resolution sections and vague phrases (US-S2.1).
     */
    @Test
    void testAnalyzeClarityDetectsMissingStructureAndVaguePhrases() {
        LessonLearned vagueLesson = new LessonLearned(
                103, "db issue", "it broke and didn't work",
                "psingh", "Database", System.currentTimeMillis());

        List<String> suggestions = CuratorAIService.analyzeClarity(vagueLesson);
        assertTrue(suggestions.stream().anyMatch(s -> s.contains("Title Clarity")));
        assertTrue(suggestions.stream().anyMatch(s -> s.contains("Missing [Root Cause]")));
        assertTrue(suggestions.stream().anyMatch(s -> s.contains("Vague Phrase Detected")));
    }

    /**
     * Validates {@link CuratorAIService#generateRefinedDraft(LessonLearned)} and
     * {@link CuratorAIService#generateRefinedTitle(LessonLearned)} produce structured,
     * length-safe drafts that preserve original context (US-S2.1).
     */
    @Test
    void testGenerateRefinedDraftPreservesOriginalContext() {
        LessonLearned rawLesson = new LessonLearned(
                104, "crash on login", "it broke when loading user roles",
                "psingh", "Security", System.currentTimeMillis());

        String refinedTitle = CuratorAIService.generateRefinedTitle(rawLesson);
        String refinedDesc = CuratorAIService.generateRefinedDraft(rawLesson);

        assertTrue(refinedTitle.startsWith("Security:"));
        assertTrue(refinedTitle.length() <= 64);
        assertTrue(refinedDesc.contains("[Context - Security]"));
        assertTrue(refinedDesc.contains("[Root Cause]"));
        assertTrue(refinedDesc.contains("[Resolution]"));
        assertTrue(refinedDesc.contains("the component failed at runtime"));
        assertTrue(refinedDesc.length() <= 1000);
    }

    /**
     * Validates {@link DatabaseCurationDAO#saveApprovedTags(int, String, String)},
     * {@link DatabaseCurationDAO#getApprovedTags(int)}, and
     * {@link DatabaseCurationDAO#getAllApprovedTagsMap()} persist and update tags (US-S1.2).
     *
     * @throws SQLException if database operation fails
     */
    @Test
    void testSaveUpdateAndFetchApprovedTags() throws SQLException {
        assertTrue(curationDAO.saveApprovedTags(201, "H2, SQL, jdbc", "CuratorPranjal"));
        assertEquals("h2, sql, jdbc", curationDAO.getApprovedTags(201));

        // Upsert update on same lessonId
        assertTrue(curationDAO.saveApprovedTags(201, "h2, persistence, cwe-89", "CuratorPranjal"));
        assertEquals("h2, persistence, cwe-89", curationDAO.getApprovedTags(201));

        Map<Integer, String> allTags = curationDAO.getAllApprovedTagsMap();
        assertEquals(1, allTags.size());
        assertEquals("h2, persistence, cwe-89", allTags.get(201));

        assertFalse(curationDAO.saveApprovedTags(-5, "invalid", "Curator"));
        assertEquals("", curationDAO.getApprovedTags(999999));
    }

    /**
     * Validates {@link DatabaseCurationDAO#recordRefinementAudit(RefinementAuditRecord)} and
     * {@link DatabaseCurationDAO#getAuditHistoryForLesson(int)} preserve edit accountability (US-S2.2).
     *
     * @throws SQLException if database operation fails
     */
    @Test
    void testRecordAndFetchRefinementAuditTrail() throws SQLException {
        RefinementAuditRecord record = new RefinementAuditRecord(
                -1, 301, "raw title", "it broke on launch",
                "Database: H2 Launch Lock Fix",
                "[Context - Database] Resolved H2 lock on startup.",
                "CuratorPranjal", 1700000000000L);

        int auditId = curationDAO.recordRefinementAudit(record);
        assertTrue(auditId > 0);

        List<RefinementAuditRecord> history = curationDAO.getAuditHistoryForLesson(301);
        assertEquals(1, history.size());
        assertEquals("CuratorPranjal", history.get(0).getCuratorUsername());
        assertEquals("raw title", history.get(0).getOriginalTitle());
        assertEquals("Database: H2 Launch Lock Fix", history.get(0).getRefinedTitle());

        assertEquals(-1, curationDAO.recordRefinementAudit(null));
    }

    /**
     * Security negative test validating {@link DatabaseCurationDAO} neutralizes SQL injection
     * payloads in both tags and refinement audit fields via PreparedStatement (CWE-89).
     *
     * @throws SQLException if database operation fails
     */
    @Test
    void testSqlInjectionDefenseInTagsAndAudit() throws SQLException {
        String sqliPayload = "'); DROP TABLE lessonSearchTags; --";

        assertTrue(curationDAO.saveApprovedTags(401, sqliPayload, "Curator"));
        assertTrue(curationDAO.getApprovedTags(401).contains("drop table"));

        RefinementAuditRecord audit = new RefinementAuditRecord(
                -1, 401, sqliPayload, sqliPayload, "Safe Title", "Safe Description",
                "Curator", System.currentTimeMillis());
        int id = curationDAO.recordRefinementAudit(audit);
        assertTrue(id > 0);
        assertEquals(1, curationDAO.getAuditHistoryForLesson(401).size());
    }
}