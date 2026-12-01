package entityClasses;

/*******
 * <p> Title: MergedEffortStats Entity Class. </p>
 *
 * <p> Description: Encapsulates aggregated time and effort statistics merged from two or more
 * {@link LessonLearned} instances, along with granular role-based visibility controls.
 * Satisfies TP3 Staff User Stories US-S3.1, US-S3.2, US-S4.1, US-S4.2, and US-R1. </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Validated by JUnit 5 test suite
 * {@code testing.EffortStatsJUnitTest} (specifically {@code testEntityDefaultsAndAccessors},
 * {@code testMergeOddInstanceCount}, {@code testMergeEvenInstanceCount}, and
 * {@code testVisibilityTogglePersistence}) and Manual Test MT-03 in {@code Manual Tests.pdf}. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-28 TP3 Epic 3 and Epic 4 Statistics Entity
 */
public class MergedEffortStats {

    /** Auto-generated primary key in the persistent mergedStatistics table. */
    private int id;

    /**
     * Primary key of the parent lesson this statistical summary is attached to.
     * A value of 0 indicates a standalone category-level benchmark summary.
     */
    private int parentLessonId;

    /** Technical category shared by or assigned to the merged statistical summary. */
    private String category;

    /** Comma-separated list of source LessonLearned IDs included in this merge (e.g., "101,102"). */
    private String sourceLessonIds;

    /** Number of lesson instances combined into this summary (must be >= 2). */
    private int instanceCount;

    /** Arithmetic mean of timeSpentMinutes across all merged lesson instances. */
    private double meanMinutes;

    /** Statistical median of timeSpentMinutes across all merged lesson instances. */
    private double medianMinutes;

    /** Minimum timeSpentMinutes observed across the merged instances. */
    private int minMinutes;

    /** Maximum timeSpentMinutes observed across the merged instances. */
    private int maxMinutes;

    /**
     * Anonymized combined summary of qualitative team effort notes.
     * WHY: Individual contributor usernames are intentionally omitted from this field
     * to honor US-R1 (Contributor Isolation) when summaries are shared with contributors.
     */
    private String combinedEffortSummary;

    /**
     * Optional internal assessment note written by a curator or staff member.
     * WHY: Kept separate from combinedEffortSummary so backend queries can strip internal
     * staff commentary even when aggregated numeric metrics are made visible to contributors.
     */
    private String internalAssessmentNote;

    /**
     * Granular visibility flag (US-S4.1 and US-S4.2).
     * Defaults to false (Staff/Curator Only) to enforce fail-closed privacy by default.
     */
    private boolean visibleToContributor;

    /** Username of the curator or staff member who created this merged summary. */
    private String createdByCurator;

    /** Creation timestamp in epoch milliseconds. */
    private long createdAt;

    /**
     * Default constructor initializing safe sentinel values and fail-closed visibility.
     */
    public MergedEffortStats() {
        this.id = -1;
        this.parentLessonId = 0;
        this.category = "General";
        this.sourceLessonIds = "";
        this.instanceCount = 0;
        this.meanMinutes = 0.0;
        this.medianMinutes = 0.0;
        this.minMinutes = 0;
        this.maxMinutes = 0;
        this.combinedEffortSummary = "";
        this.internalAssessmentNote = "";
        // WHY: Default to false (Staff/Curator Only) so unreviewed benchmarks never leak to contributors.
        this.visibleToContributor = false;
        this.createdByCurator = "";
        this.createdAt = System.currentTimeMillis();
    }

    /**
     * Full parameterized constructor used when hydrating records from JDBC ResultSets
     * or constructing newly merged summaries in {@link EffortStatsAggregator}.
     *
     * @param id primary key identifier (-1 before database insert)
     * @param parentLessonId parent lesson ID (0 if standalone)
     * @param category domain category label
     * @param sourceLessonIds comma-separated source lesson IDs
     * @param instanceCount number of merged lesson instances
     * @param meanMinutes arithmetic mean of time spent in minutes
     * @param medianMinutes median of time spent in minutes
     * @param minMinutes minimum time spent in minutes
     * @param maxMinutes maximum time spent in minutes
     * @param combinedEffortSummary anonymized combined team effort summary
     * @param internalAssessmentNote internal staff/curator assessment note
     * @param visibleToContributor true if visible to contributors, false for Staff/Curator Only
     * @param createdByCurator username of the curator who generated the summary
     * @param createdAt epoch timestamp in milliseconds
     */
    public MergedEffortStats(int id, int parentLessonId, String category, String sourceLessonIds,
                             int instanceCount, double meanMinutes, double medianMinutes,
                             int minMinutes, int maxMinutes, String combinedEffortSummary,
                             String internalAssessmentNote, boolean visibleToContributor,
                             String createdByCurator, long createdAt) {
        this.id = id;
        this.parentLessonId = Math.max(0, parentLessonId);
        this.category = (category != null && !category.trim().isEmpty()) ? category.trim() : "General";
        this.sourceLessonIds = (sourceLessonIds != null) ? sourceLessonIds.trim() : "";
        this.instanceCount = Math.max(0, instanceCount);
        this.meanMinutes = Math.max(0.0, meanMinutes);
        this.medianMinutes = Math.max(0.0, medianMinutes);
        this.minMinutes = Math.max(0, minMinutes);
        this.maxMinutes = Math.max(0, maxMinutes);
        this.combinedEffortSummary = (combinedEffortSummary != null) ? combinedEffortSummary.trim() : "";
        this.internalAssessmentNote = (internalAssessmentNote != null) ? internalAssessmentNote.trim() : "";
        this.visibleToContributor = visibleToContributor;
        this.createdByCurator = (createdByCurator != null) ? createdByCurator.trim() : "";
        this.createdAt = createdAt;
    }

    /**
     * Returns the primary key ID of this statistical summary.
     *
     * @return integer primary key ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the primary key ID of this statistical summary.
     *
     * @param id integer primary key ID
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Returns the parent lesson ID this summary is attached to.
     *
     * @return parent lesson ID (0 if standalone)
     */
    public int getParentLessonId() {
        return parentLessonId;
    }

    /**
     * Sets the parent lesson ID.
     *
     * @param parentLessonId parent lesson ID
     */
    public void setParentLessonId(int parentLessonId) {
        this.parentLessonId = Math.max(0, parentLessonId);
    }

    /**
     * Returns the technical category of the merged summary.
     *
     * @return category string
     */
    public String getCategory() {
        return category;
    }

    /**
     * Sets the technical category of the merged summary.
     *
     * @param category category string
     */
    public void setCategory(String category) {
        this.category = (category != null && !category.trim().isEmpty()) ? category.trim() : "General";
    }

    /**
     * Returns the comma-separated source lesson IDs.
     *
     * @return CSV string of source IDs
     */
    public String getSourceLessonIds() {
        return sourceLessonIds;
    }

    /**
     * Sets the comma-separated source lesson IDs.
     *
     * @param sourceLessonIds CSV string of source IDs
     */
    public void setSourceLessonIds(String sourceLessonIds) {
        this.sourceLessonIds = (sourceLessonIds != null) ? sourceLessonIds.trim() : "";
    }

    /**
     * Returns the count of merged lesson instances.
     *
     * @return integer instance count
     */
    public int getInstanceCount() {
        return instanceCount;
    }

    /**
     * Sets the count of merged lesson instances.
     *
     * @param instanceCount integer instance count
     */
    public void setInstanceCount(int instanceCount) {
        this.instanceCount = Math.max(0, instanceCount);
    }

    /**
     * Returns the mean time spent in minutes.
     *
     * @return mean minutes
     */
    public double getMeanMinutes() {
        return meanMinutes;
    }

    /**
     * Sets the mean time spent in minutes.
     *
     * @param meanMinutes mean minutes
     */
    public void setMeanMinutes(double meanMinutes) {
        this.meanMinutes = Math.max(0.0, meanMinutes);
    }

    /**
     * Returns the median time spent in minutes.
     *
     * @return median minutes
     */
    public double getMedianMinutes() {
        return medianMinutes;
    }

    /**
     * Sets the median time spent in minutes.
     *
     * @param medianMinutes median minutes
     */
    public void setMedianMinutes(double medianMinutes) {
        this.medianMinutes = Math.max(0.0, medianMinutes);
    }

    /**
     * Returns the minimum time spent in minutes.
     *
     * @return minimum minutes
     */
    public int getMinMinutes() {
        return minMinutes;
    }

    /**
     * Sets the minimum time spent in minutes.
     *
     * @param minMinutes minimum minutes
     */
    public void setMinMinutes(int minMinutes) {
        this.minMinutes = Math.max(0, minMinutes);
    }

    /**
     * Returns the maximum time spent in minutes.
     *
     * @return maximum minutes
     */
    public int getMaxMinutes() {
        return maxMinutes;
    }

    /**
     * Sets the maximum time spent in minutes.
     *
     * @param maxMinutes maximum minutes
     */
    public void setMaxMinutes(int maxMinutes) {
        this.maxMinutes = Math.max(0, maxMinutes);
    }

    /**
     * Returns the anonymized combined team effort summary.
     *
     * @return combined effort summary string
     */
    public String getCombinedEffortSummary() {
        return combinedEffortSummary;
    }

    /**
     * Sets the anonymized combined team effort summary.
     *
     * @param combinedEffortSummary combined effort summary string
     */
    public void setCombinedEffortSummary(String combinedEffortSummary) {
        this.combinedEffortSummary = (combinedEffortSummary != null) ? combinedEffortSummary.trim() : "";
    }

    /**
     * Returns the internal curator/staff assessment note.
     *
     * @return internal assessment note string
     */
    public String getInternalAssessmentNote() {
        return internalAssessmentNote;
    }

    /**
     * Sets the internal curator/staff assessment note.
     *
     * @param internalAssessmentNote internal assessment note string
     */
    public void setInternalAssessmentNote(String internalAssessmentNote) {
        this.internalAssessmentNote = (internalAssessmentNote != null) ? internalAssessmentNote.trim() : "";
    }

    /**
     * Evaluates whether this statistical summary is visible to contributors.
     *
     * @return true if visible to contributors, false if restricted to Staff/Curator Only
     */
    public boolean isVisibleToContributor() {
        return visibleToContributor;
    }

    /**
     * Sets whether this statistical summary is visible to contributors.
     *
     * @param visibleToContributor true for Contributor visibility, false for Staff/Curator Only
     */
    public void setVisibleToContributor(boolean visibleToContributor) {
        this.visibleToContributor = visibleToContributor;
    }

    /**
     * Returns a human-readable visibility badge label for JavaFX TableView rendering.
     *
     * @return "Visible to Contributor" or "Staff/Curator Only"
     */
    public String getVisibilityLabel() {
        return visibleToContributor ? "Visible to Contributor" : "Staff/Curator Only";
    }

    /**
     * Returns the username of the curator who created this merged summary.
     *
     * @return curator username
     */
    public String getCreatedByCurator() {
        return createdByCurator;
    }

    /**
     * Sets the username of the curator who created this merged summary.
     *
     * @param createdByCurator curator username
     */
    public void setCreatedByCurator(String createdByCurator) {
        this.createdByCurator = (createdByCurator != null) ? createdByCurator.trim() : "";
    }

    /**
     * Returns the creation timestamp in epoch milliseconds.
     *
     * @return creation timestamp
     */
    public long getCreatedAt() {
        return createdAt;
    }

    /**
     * Sets the creation timestamp in epoch milliseconds.
     *
     * @param createdAt creation timestamp
     */
    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}