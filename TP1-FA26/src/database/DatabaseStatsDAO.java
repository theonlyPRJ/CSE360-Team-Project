package database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import entityClasses.MergedEffortStats;

/*******
 * <p> Title: DatabaseStatsDAO Class. </p>
 *
 * <p> Description: Modular Data Access Object (DAO) responsible for persisting and querying
 * {@link MergedEffortStats} records in the embedded H2 database. Uses 100% parameterized
 * {@link PreparedStatement} queries to eliminate SQL injection (CWE-89) and enforces
 * Epic 4 role-based visibility isolation directly in SQL (US-S4.1, US-S4.2, US-R1). </p>
 *
 * <p> Architectural Rationale: Implemented as a dedicated DAO class accepting a JDBC
 * {@link Connection} rather than appending hundreds of lines to {@code Database.java},
 * preventing Git merge conflicts during parallel TP3 development and enabling isolated
 * in-memory H2 JUnit testing. </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Validated by JUnit 5 test suite
 * {@code testing.EffortStatsJUnitTest} ({@code testSaveAndFetchMergedStats},
 * {@code testVisibilityTogglePersistence}, {@code testContributorSqlVisibilityEnforcement},
 * {@code testSqlInjectionDefenseInNotes}, and {@code testDeleteMergedStats}). </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-28 TP3 Epic 3 and Epic 4 Parameterized H2 DAO
 */
public class DatabaseStatsDAO {

    /** Active JDBC connection shared with the Foundations H2 database or in-memory test DB. */
    private final Connection connection;

    /**
     * Constructs a DatabaseStatsDAO bound to the supplied JDBC connection and ensures
     * the {@code mergedStatistics} table exists.
     *
     * @param connection active non-null JDBC connection
     * @throws SQLException if schema initialization fails
     * @throws IllegalArgumentException if connection is null
     */
    public DatabaseStatsDAO(Connection connection) throws SQLException {
        if (connection == null) {
            throw new IllegalArgumentException("DatabaseStatsDAO requires a non-null JDBC Connection.");
        }
        this.connection = connection;
        createMergedStatsTable();
    }

    /**
     * Creates the {@code mergedStatistics} table if it does not already exist.
     *
     * <p> WHY: Using IF NOT EXISTS guarantees idempotent startup across both production
     * disk-backed H2 databases and ephemeral in-memory JUnit databases. </p>
     *
     * @throws SQLException if DDL execution fails
     */
    public void createMergedStatsTable() throws SQLException {
        String createSql = "CREATE TABLE IF NOT EXISTS mergedStatistics ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "parentLessonId INT DEFAULT 0, "
                + "category VARCHAR(255) NOT NULL, "
                + "sourceLessonIds VARCHAR(500) NOT NULL, "
                + "instanceCount INT NOT NULL, "
                + "meanMinutes DOUBLE NOT NULL, "
                + "medianMinutes DOUBLE NOT NULL, "
                + "minMinutes INT NOT NULL, "
                + "maxMinutes INT NOT NULL, "
                + "combinedEffortSummary CLOB, "
                + "internalAssessmentNote CLOB, "
                + "isVisibleToContributor BOOLEAN DEFAULT FALSE NOT NULL, "
                + "createdByCurator VARCHAR(255) NOT NULL, "
                + "createdAt BIGINT NOT NULL"
                + ")";
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createSql);
        }
    }

    /**
     * Persists a newly aggregated {@link MergedEffortStats} summary and assigns its
     * auto-generated primary key ID.
     *
     * <p> Requirement Trace: US-S3.1 and US-S4.1. </p>
     * <p> Validated by: {@code EffortStatsJUnitTest.testSaveAndFetchMergedStats()} and
     * {@code EffortStatsJUnitTest.testSqlInjectionDefenseInNotes()}. </p>
     *
     * @param stats the MergedEffortStats entity to insert
     * @return generated primary key ID (> 0), or -1 if insertion failed
     * @throws SQLException if a database access error occurs
     */
    public int saveMergedStats(MergedEffortStats stats) throws SQLException {
        if (stats == null) {
            return -1;
        }
        // WHY: PreparedStatement binds all user/curator text as typed parameters, preventing
        // SQL injection (CWE-89) even if notes contain quotes or SQL control characters.
        String insertSql = "INSERT INTO mergedStatistics ("
                + "parentLessonId, category, sourceLessonIds, instanceCount, "
                + "meanMinutes, medianMinutes, minMinutes, maxMinutes, "
                + "combinedEffortSummary, internalAssessmentNote, "
                + "isVisibleToContributor, createdByCurator, createdAt"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, stats.getParentLessonId());
            pstmt.setString(2, stats.getCategory());
            pstmt.setString(3, stats.getSourceLessonIds());
            pstmt.setInt(4, stats.getInstanceCount());
            pstmt.setDouble(5, stats.getMeanMinutes());
            pstmt.setDouble(6, stats.getMedianMinutes());
            pstmt.setInt(7, stats.getMinMinutes());
            pstmt.setInt(8, stats.getMaxMinutes());
            pstmt.setString(9, stats.getCombinedEffortSummary());
            pstmt.setString(10, stats.getInternalAssessmentNote());
            pstmt.setBoolean(11, stats.isVisibleToContributor());
            pstmt.setString(12, stats.getCreatedByCurator());
            pstmt.setLong(13, stats.getCreatedAt());

            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = pstmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        int generatedId = keys.getInt(1);
                        stats.setId(generatedId);
                        return generatedId;
                    }
                }
            }
        }
        return -1;
    }

    /**
     * Retrieves all merged statistical summaries for Staff and Curator dashboards,
     * regardless of contributor visibility status.
     *
     * <p> Requirement Trace: US-S3.2 (Statistical Summary Visualization). </p>
     * <p> Validated by: {@code EffortStatsJUnitTest.testSaveAndFetchMergedStats()}. </p>
     *
     * @return list of all MergedEffortStats records ordered newest first
     * @throws SQLException if a database access error occurs
     */
    public List<MergedEffortStats> getAllMergedStats() throws SQLException {
        List<MergedEffortStats> results = new ArrayList<>();
        String querySql = "SELECT * FROM mergedStatistics ORDER BY id DESC";

        try (PreparedStatement pstmt = connection.prepareStatement(querySql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                results.add(mapRow(rs, true));
            }
        }
        return results;
    }

    /**
     * Retrieves ONLY statistical summaries explicitly marked {@code isVisibleToContributor = TRUE}
     * for a specific parent lesson (or standalone benchmarks with parentLessonId = 0).
     *
     * <p> Requirement Trace: US-S4.2 (Role-Based Rendering Enforcement) and US-R1. </p>
     * <p> WHY: Enforcing {@code isVisibleToContributor = TRUE} directly in the SQL WHERE clause
     * and omitting {@code internalAssessmentNote} from the mapped object prevents unauthorized
     * data exposure even if a UI component forgets to check visibility flags. </p>
     * <p> Validated by: {@code EffortStatsJUnitTest.testContributorSqlVisibilityEnforcement()}. </p>
     *
     * @param parentLessonId target parent lesson ID (or 0 to fetch all contributor-visible summaries)
     * @return list of sanitized, anonymized MergedEffortStats visible to contributors
     * @throws SQLException if a database access error occurs
     */
    public List<MergedEffortStats> getVisibleStatsForContributor(int parentLessonId) throws SQLException {
        List<MergedEffortStats> results = new ArrayList<>();
        String querySql = (parentLessonId > 0)
                ? "SELECT id, parentLessonId, category, instanceCount, meanMinutes, medianMinutes, "
                    + "minMinutes, maxMinutes, combinedEffortSummary, isVisibleToContributor, createdAt "
                    + "FROM mergedStatistics WHERE isVisibleToContributor = TRUE "
                    + "AND (parentLessonId = ? OR parentLessonId = 0) ORDER BY id DESC"
                : "SELECT id, parentLessonId, category, instanceCount, meanMinutes, medianMinutes, "
                    + "minMinutes, maxMinutes, combinedEffortSummary, isVisibleToContributor, createdAt "
                    + "FROM mergedStatistics WHERE isVisibleToContributor = TRUE ORDER BY id DESC";

        try (PreparedStatement pstmt = connection.prepareStatement(querySql)) {
            if (parentLessonId > 0) {
                pstmt.setInt(1, parentLessonId);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs, false));
                }
            }
        }
        return results;
    }

    /**
     * Looks up a single {@link MergedEffortStats} record by primary key ID.
     *
     * @param statsId primary key ID
     * @return Optional containing the record if found, or Optional.empty()
     * @throws SQLException if a database access error occurs
     */
    public Optional<MergedEffortStats> findById(int statsId) throws SQLException {
        if (statsId <= 0) {
            return Optional.empty();
        }
        String querySql = "SELECT * FROM mergedStatistics WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(querySql)) {
            pstmt.setInt(1, statsId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs, true));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Toggles the {@code isVisibleToContributor} visibility flag on an existing statistical summary.
     *
     * <p> Requirement Trace: US-S4.1 (Toggle Statistical Visibility). </p>
     * <p> Validated by: {@code EffortStatsJUnitTest.testVisibilityTogglePersistence()}. </p>
     *
     * @param statsId primary key ID of the summary to update
     * @param visibleToContributor true to expose to contributors, false to restrict to Staff/Curator Only
     * @return true if the record existed and was updated, false otherwise
     * @throws SQLException if a database access error occurs
     */
    public boolean updateStatsVisibility(int statsId, boolean visibleToContributor) throws SQLException {
        if (statsId <= 0) {
            return false;
        }
        String updateSql = "UPDATE mergedStatistics SET isVisibleToContributor = ? WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(updateSql)) {
            pstmt.setBoolean(1, visibleToContributor);
            pstmt.setInt(2, statsId);
            return pstmt.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a merged statistical summary by primary key ID.
     *
     * <p> Validated by: {@code EffortStatsJUnitTest.testDeleteMergedStats()}. </p>
     *
     * @param statsId primary key ID to delete
     * @return true if deleted, false if ID not found
     * @throws SQLException if a database access error occurs
     */
    public boolean deleteMergedStats(int statsId) throws SQLException {
        if (statsId <= 0) {
            return false;
        }
        String deleteSql = "DELETE FROM mergedStatistics WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(deleteSql)) {
            pstmt.setInt(1, statsId);
            return pstmt.executeUpdate() > 0;
        }
    }

    /**
     * Maps a JDBC ResultSet row into a {@link MergedEffortStats} instance.
     *
     * @param rs active ResultSet positioned at a valid row
     * @param includeStaffFields true for Staff/Curator queries, false for Contributor-sanitized queries
     * @return hydrated MergedEffortStats object
     * @throws SQLException if column extraction fails
     */
    private MergedEffortStats mapRow(ResultSet rs, boolean includeStaffFields) throws SQLException {
        return new MergedEffortStats(
                rs.getInt("id"),
                rs.getInt("parentLessonId"),
                rs.getString("category"),
                includeStaffFields ? rs.getString("sourceLessonIds") : "[Anonymized]",
                rs.getInt("instanceCount"),
                rs.getDouble("meanMinutes"),
                rs.getDouble("medianMinutes"),
                rs.getInt("minMinutes"),
                rs.getInt("maxMinutes"),
                rs.getString("combinedEffortSummary"),
                includeStaffFields ? rs.getString("internalAssessmentNote") : "",
                rs.getBoolean("isVisibleToContributor"),
                includeStaffFields ? rs.getString("createdByCurator") : "Curator",
                rs.getLong("createdAt")
        );
    }
}