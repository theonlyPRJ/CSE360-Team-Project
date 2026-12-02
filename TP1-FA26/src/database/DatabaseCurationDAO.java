package database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import entityClasses.CuratorAIService;
import entityClasses.CuratorAIService.RefinementAuditRecord;

/*******
 * <p> Title: DatabaseCurationDAO Class. </p>
 *
 * <p> Description: Modular Data Access Object (DAO) managing H2 persistence for TP3 Curator
 * Epic 1 (curator-approved search tags in {@code lessonSearchTags}) and Curator Epic 2
 * (side-by-side refinement audit trails in {@code lessonRefinementAudit}). Uses 100%
 * parameterized {@link PreparedStatement} queries to neutralize SQL injection (CWE-89). </p>
 *
 * <p> Architectural Rationale: Built as an independent DAO accepting a JDBC {@link Connection}
 * so it integrates cleanly alongside {@code DatabaseStatsDAO} without causing merge conflicts
 * in {@code Database.java} and supports deterministic in-memory H2 JUnit 5 tests. </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Validated by JUnit 5 test suite
 * {@code testing.CuratorEpics12JUnitTest} ({@code testSaveUpdateAndFetchApprovedTags},
 * {@code testRecordAndFetchRefinementAuditTrail}, and
 * {@code testSqlInjectionDefenseInTagsAndAudit}) and Manual Tests MT-01 and MT-02. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-29 TP3 Epic 1 and Epic 2 Parameterized H2 DAO
 */
public class DatabaseCurationDAO {

    /** Active JDBC connection shared with the Foundations H2 database or isolated test DB. */
    private final Connection connection;

    /**
     * Constructs a DatabaseCurationDAO bound to the supplied JDBC connection and initializes
     * both {@code lessonSearchTags} and {@code lessonRefinementAudit} tables if absent.
     *
     * @param connection active non-null JDBC connection
     * @throws SQLException if schema initialization fails
     * @throws IllegalArgumentException if connection is null
     */
    public DatabaseCurationDAO(Connection connection) throws SQLException {
        if (connection == null) {
            throw new IllegalArgumentException("DatabaseCurationDAO requires a non-null JDBC Connection.");
        }
        this.connection = connection;
        createCurationTables();
    }

    /**
     * Idempotently creates the Epic 1 and Epic 2 persistence tables.
     *
     * @throws SQLException if DDL execution fails
     */
    public void createCurationTables() throws SQLException {
        String createTagsSql = "CREATE TABLE IF NOT EXISTS lessonSearchTags ("
                + "lessonId INT PRIMARY KEY, "
                + "approvedTags CLOB NOT NULL, "
                + "updatedBy VARCHAR(255) NOT NULL, "
                + "updatedAt BIGINT NOT NULL"
                + ")";

        String createAuditSql = "CREATE TABLE IF NOT EXISTS lessonRefinementAudit ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "lessonId INT NOT NULL, "
                + "originalTitle VARCHAR(255) NOT NULL, "
                + "originalDescription CLOB NOT NULL, "
                + "refinedTitle VARCHAR(255) NOT NULL, "
                + "refinedDescription CLOB NOT NULL, "
                + "curatorUsername VARCHAR(255) NOT NULL, "
                + "editedAt BIGINT NOT NULL"
                + ")";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createTagsSql);
            stmt.execute(createAuditSql);
        }
    }

    // =========================================================================
    // EPIC 1: APPROVED SEARCH TAG PERSISTENCE (US-S1.2, US-S1.3)
    // =========================================================================

    /**
     * Saves or updates curator-approved search terms for a specific lesson (US-S1.2).
     *
     * <p> WHY: Uses an explicit UPDATE-then-INSERT upsert pattern with PreparedStatement
     * rather than dialect-specific MERGE syntax so it remains portable across H2 versions. </p>
     *
     * <p> Validated by: {@code CuratorEpics12JUnitTest.testSaveUpdateAndFetchApprovedTags()}
     * and {@code CuratorEpics12JUnitTest.testSqlInjectionDefenseInTagsAndAudit()}. </p>
     *
     * @param lessonId positive primary key ID of the target lesson
     * @param rawApprovedTags comma-separated tag list approved by the curator
     * @param curatorUsername username of the curator approving the tags
     * @return true if persisted successfully, false if lessonId is invalid
     * @throws SQLException if a database error occurs
     */
    public boolean saveApprovedTags(int lessonId, String rawApprovedTags, String curatorUsername) throws SQLException {
        if (lessonId <= 0) {
            return false;
        }
        String normalizedTags = CuratorAIService.normalizeTagList(rawApprovedTags);
        String curator = (curatorUsername != null && !curatorUsername.trim().isEmpty())
                ? curatorUsername.trim()
                : "Curator";
        long now = System.currentTimeMillis();

        String updateSql = "UPDATE lessonSearchTags SET approvedTags = ?, updatedBy = ?, updatedAt = ? WHERE lessonId = ?";
        try (PreparedStatement updateStmt = connection.prepareStatement(updateSql)) {
            updateStmt.setString(1, normalizedTags);
            updateStmt.setString(2, curator);
            updateStmt.setLong(3, now);
            updateStmt.setInt(4, lessonId);
            if (updateStmt.executeUpdate() > 0) {
                return true;
            }
        }

        String insertSql = "INSERT INTO lessonSearchTags (lessonId, approvedTags, updatedBy, updatedAt) VALUES (?, ?, ?, ?)";
        try (PreparedStatement insertStmt = connection.prepareStatement(insertSql)) {
            insertStmt.setInt(1, lessonId);
            insertStmt.setString(2, normalizedTags);
            insertStmt.setString(3, curator);
            insertStmt.setLong(4, now);
            return insertStmt.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves the curator-approved search tag string for a single lesson.
     *
     * @param lessonId primary key ID of the lesson
     * @return approved comma-separated tags, or empty string if none saved
     * @throws SQLException if a database error occurs
     */
    public String getApprovedTags(int lessonId) throws SQLException {
        if (lessonId <= 0) {
            return "";
        }
        String querySql = "SELECT approvedTags FROM lessonSearchTags WHERE lessonId = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(querySql)) {
            pstmt.setInt(1, lessonId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String tags = rs.getString("approvedTags");
                    return tags != null ? tags : "";
                }
            }
        }
        return "";
    }

    /**
     * Retrieves a map of all lesson IDs to their curator-approved search tags for fast
     * enhanced search filtering (US-S1.3).
     *
     * @return map of lessonId to approvedTags CSV string
     * @throws SQLException if a database error occurs
     */
    public Map<Integer, String> getAllApprovedTagsMap() throws SQLException {
        Map<Integer, String> result = new LinkedHashMap<>();
        String querySql = "SELECT lessonId, approvedTags FROM lessonSearchTags";
        try (PreparedStatement pstmt = connection.prepareStatement(querySql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getInt("lessonId"), rs.getString("approvedTags"));
            }
        }
        return result;
    }

    // =========================================================================
    // EPIC 2: REFINEMENT AUDIT TRAIL PERSISTENCE (US-S2.2)
    // =========================================================================

    /**
     * Records a permanent audit trail entry capturing the contributor's original text,
     * the curator's refined text, the curator's username, and the edit timestamp (US-S2.2).
     *
     * <p> Validated by: {@code CuratorEpics12JUnitTest.testRecordAndFetchRefinementAuditTrail()}
     * and {@code CuratorEpics12JUnitTest.testSqlInjectionDefenseInTagsAndAudit()}. </p>
     *
     * @param record the RefinementAuditRecord to persist
     * @return generated primary key ID (> 0), or -1 if invalid
     * @throws SQLException if a database error occurs
     */
    public int recordRefinementAudit(RefinementAuditRecord record) throws SQLException {
        if (record == null || record.getLessonId() <= 0) {
            return -1;
        }
        String insertSql = "INSERT INTO lessonRefinementAudit ("
                + "lessonId, originalTitle, originalDescription, refinedTitle, refinedDescription, "
                + "curatorUsername, editedAt) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, record.getLessonId());
            pstmt.setString(2, record.getOriginalTitle());
            pstmt.setString(3, record.getOriginalDescription());
            pstmt.setString(4, record.getRefinedTitle());
            pstmt.setString(5, record.getRefinedDescription());
            pstmt.setString(6, record.getCuratorUsername());
            pstmt.setLong(7, record.getEditedAt());

            if (pstmt.executeUpdate() > 0) {
                try (ResultSet keys = pstmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
            }
        }
        return -1;
    }

    /**
     * Retrieves all refinement audit entries for a specific lesson, ordered newest first (US-S2.2).
     *
     * @param lessonId target lesson ID
     * @return list of RefinementAuditRecord entries
     * @throws SQLException if a database error occurs
     */
    public List<RefinementAuditRecord> getAuditHistoryForLesson(int lessonId) throws SQLException {
        List<RefinementAuditRecord> history = new ArrayList<>();
        if (lessonId <= 0) {
            return history;
        }
        String querySql = "SELECT * FROM lessonRefinementAudit WHERE lessonId = ? ORDER BY id DESC";
        try (PreparedStatement pstmt = connection.prepareStatement(querySql)) {
            pstmt.setInt(1, lessonId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    history.add(mapAuditRow(rs));
                }
            }
        }
        return history;
    }

    /**
     * Retrieves all refinement audit records across all lessons, ordered newest first.
     *
     * @return list of all RefinementAuditRecord entries
     * @throws SQLException if a database error occurs
     */
    public List<RefinementAuditRecord> getAllAuditRecords() throws SQLException {
        List<RefinementAuditRecord> history = new ArrayList<>();
        String querySql = "SELECT * FROM lessonRefinementAudit ORDER BY id DESC";
        try (PreparedStatement pstmt = connection.prepareStatement(querySql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                history.add(mapAuditRow(rs));
            }
        }
        return history;
    }

    private RefinementAuditRecord mapAuditRow(ResultSet rs) throws SQLException {
        return new RefinementAuditRecord(
                rs.getInt("id"),
                rs.getInt("lessonId"),
                rs.getString("originalTitle"),
                rs.getString("originalDescription"),
                rs.getString("refinedTitle"),
                rs.getString("refinedDescription"),
                rs.getString("curatorUsername"),
                rs.getLong("editedAt")
        );
    }
}