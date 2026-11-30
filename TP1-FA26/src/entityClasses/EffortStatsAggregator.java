package entityClasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/*******
 * <p> Title: EffortStatsAggregator Utility Class. </p>
 *
 * <p> Description: Business-logic aggregation engine for TP3 Epic 3 (US-S3.1, US-S3.2) and
 * Epic 4 (US-S4.2, US-R1). Merges time and effort metrics from two or more
 * {@link LessonLearned} instances into a statistically useful {@link MergedEffortStats}
 * summary, anonymizes peer effort notes to preserve contributor isolation, and provides
 * role-based filtering guards. </p>
 *
 * <p> Architectural Pattern: Stateless Service / Domain Helper in the Entity layer.
 * Decouples mathematical aggregation and anonymization from JavaFX views and JDBC queries. </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Validated by JUnit 5 test suite
 * {@code testing.EffortStatsJUnitTest} ({@code testMergeOddInstanceCount},
 * {@code testMergeEvenInstanceCount}, {@code testMergeRejectsFewerThanTwoLessons},
 * {@code testMergeAnonymizesPeerAuthors}, and {@code testRoleBasedVisibilityFiltering}). </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-28 TP3 Epic 3 and Epic 4 Aggregation Engine
 */
public class EffortStatsAggregator {

    /** Minimum number of lesson instances required to form a valid statistical merge (US-S3.1). */
    public static final int MIN_MERGE_INSTANCES = 2;

    /** Private constructor enforcing non-instantiable utility pattern per Foundations style. */
    private EffortStatsAggregator() {
    }

    /**
     * Merges timeSpentMinutes and teamEffort from two or more {@link LessonLearned} instances
     * into a single {@link MergedEffortStats} record.
     *
     * <p> Requirement Trace: US-S3.1 (Multi-Instance Selection and Aggregation),
     * US-S4.1 (Visibility Flag Initialization), and US-R1 (Anonymized Effort Summary). </p>
     *
     * <p> Validated by: {@code EffortStatsJUnitTest.testMergeOddInstanceCount()},
     * {@code EffortStatsJUnitTest.testMergeEvenInstanceCount()},
     * {@code EffortStatsJUnitTest.testMergeRejectsFewerThanTwoLessons()}, and
     * {@code EffortStatsJUnitTest.testMergeAnonymizesPeerAuthors()}. </p>
     *
     * @param selectedLessons list of 2 or more non-null LessonLearned instances to merge
     * @param parentLessonId primary key ID of the parent lesson to attach this summary to (0 if standalone)
     * @param curatorUsername username of the curator executing the merge
     * @param internalNote optional internal staff/curator assessment note
     * @param visibleToContributor initial visibility flag (false = Staff/Curator Only)
     * @return populated MergedEffortStats entity ready for persistence
     * @throws IllegalArgumentException if selectedLessons is null or contains fewer than 2 valid entries
     */
    public static MergedEffortStats mergeLessons(List<LessonLearned> selectedLessons,
                                                 int parentLessonId,
                                                 String curatorUsername,
                                                 String internalNote,
                                                 boolean visibleToContributor) {
        if (selectedLessons == null) {
            throw new IllegalArgumentException("Cannot merge statistics: lesson selection list is null.");
        }

        // Filter out any null references defensively before enforcing the >= 2 instance rule
        List<LessonLearned> validLessons = new ArrayList<>();
        for (LessonLearned lesson : selectedLessons) {
            if (lesson != null) {
                validLessons.add(lesson);
            }
        }

        if (validLessons.size() < MIN_MERGE_INSTANCES) {
            throw new IllegalArgumentException(
                "At least " + MIN_MERGE_INSTANCES + " valid lessons are required to merge time and effort statistics."
            );
        }

        // WHY: Collect time values into an independent sortable list rather than sorting
        // selectedLessons in place, so the caller's UI selection order is never mutated.
        List<Integer> minutesList = new ArrayList<>(validLessons.size());
        Set<String> categories = new LinkedHashSet<>();
        List<String> idTokens = new ArrayList<>(validLessons.size());
        List<String> anonymizedEfforts = new ArrayList<>();

        long totalMinutes = 0;
        int minMinutes = Integer.MAX_VALUE;
        int maxMinutes = Integer.MIN_VALUE;

        for (LessonLearned lesson : validLessons) {
            int mins = Math.max(0, lesson.getTimeSpentMinutes());
            minutesList.add(mins);
            totalMinutes += mins;
            if (mins < minMinutes) {
                minMinutes = mins;
            }
            if (mins > maxMinutes) {
                maxMinutes = mins;
            }

            idTokens.add(String.valueOf(lesson.getId()));

            if (lesson.getCategory() != null && !lesson.getCategory().trim().isEmpty()) {
                categories.add(lesson.getCategory().trim());
            }

            // WHY: Strip contributor author usernames and record only anonymized effort notes
            // so US-R1 (Contributor Isolation) is preserved even when visibleToContributor is true.
            String rawEffort = lesson.getTeamEffort();
            if (rawEffort != null && !rawEffort.trim().isEmpty()) {
                String sanitized = rawEffort.trim();
                if (lesson.getAuthor() != null && !lesson.getAuthor().trim().isEmpty()) {
                    sanitized = sanitized.replace(lesson.getAuthor().trim(), "[Contributor]");
                }
                anonymizedEfforts.add(sanitized);
            }
        }

        Collections.sort(minutesList);
        double meanMinutes = Math.round(((double) totalMinutes / validLessons.size()) * 100.0) / 100.0;
        double medianMinutes = computeMedian(minutesList);

        String mergedCategory = (categories.size() == 1)
                ? categories.iterator().next()
                : (categories.isEmpty() ? "General" : "Multi-Category (" + String.join(", ", categories) + ")");

        String sourceIdsCsv = String.join(",", idTokens);

        String effortSummary = anonymizedEfforts.isEmpty()
                ? "Aggregated across " + validLessons.size() + " anonymized instances (no qualitative effort notes recorded)."
                : "Aggregated (" + validLessons.size() + " instances): "
                    + anonymizedEfforts.stream().distinct().collect(Collectors.joining(" | "));

        return new MergedEffortStats(
                -1,
                Math.max(0, parentLessonId),
                mergedCategory,
                sourceIdsCsv,
                validLessons.size(),
                meanMinutes,
                medianMinutes,
                minMinutes,
                maxMinutes,
                effortSummary,
                internalNote != null ? internalNote.trim() : "",
                visibleToContributor,
                curatorUsername != null ? curatorUsername.trim() : "Curator",
                System.currentTimeMillis()
        );
    }

    /**
     * Computes the exact statistical median from a pre-sorted non-empty list of integers.
     *
     * <p> Validated by: {@code EffortStatsJUnitTest.testMergeOddInstanceCount()} and
     * {@code EffortStatsJUnitTest.testMergeEvenInstanceCount()}. </p>
     *
     * @param sortedValues ascending sorted list of integer values
     * @return exact median rounded to 2 decimal places
     */
    public static double computeMedian(List<Integer> sortedValues) {
        if (sortedValues == null || sortedValues.isEmpty()) {
            return 0.0;
        }
        int n = sortedValues.size();
        double rawMedian;
        if (n % 2 == 1) {
            rawMedian = sortedValues.get(n / 2);
        } else {
            rawMedian = (sortedValues.get((n / 2) - 1) + sortedValues.get(n / 2)) / 2.0;
        }
        return Math.round(rawMedian * 100.0) / 100.0;
    }

    /**
     * Applies defense-in-depth role-based visibility filtering (US-S4.2 and US-R1).
     *
     * <p> WHY: Even though {@code DatabaseStatsDAO.getVisibleStatsForContributor} already
     * filters at the SQL layer, enforcing the same rule here protects in-memory lists and
     * strips {@code internalAssessmentNote} and raw {@code sourceLessonIds} from contributor
     * views so private staff notes and peer IDs cannot leak. </p>
     *
     * <p> Validated by: {@code EffortStatsJUnitTest.testRoleBasedVisibilityFiltering()}. </p>
     *
     * @param allStats full list of MergedEffortStats records
     * @param isStaffOrCurator true if acting user has Staff, Curator, or Admin privileges
     * @return unmodifiable list containing only records authorized for the user's role
     */
    public static List<MergedEffortStats> filterForRole(List<MergedEffortStats> allStats, boolean isStaffOrCurator) {
        if (allStats == null || allStats.isEmpty()) {
            return Collections.emptyList();
        }
        if (isStaffOrCurator) {
            return Collections.unmodifiableList(new ArrayList<>(allStats));
        }

        List<MergedEffortStats> contributorView = new ArrayList<>();
        for (MergedEffortStats stats : allStats) {
            if (stats != null && stats.isVisibleToContributor()) {
                // Return a sanitized copy with internal staff notes and raw peer IDs redacted
                MergedEffortStats sanitizedCopy = new MergedEffortStats(
                        stats.getId(),
                        stats.getParentLessonId(),
                        stats.getCategory(),
                        "[Anonymized]",
                        stats.getInstanceCount(),
                        stats.getMeanMinutes(),
                        stats.getMedianMinutes(),
                        stats.getMinMinutes(),
                        stats.getMaxMinutes(),
                        stats.getCombinedEffortSummary(),
                        "",
                        true,
                        "Curator",
                        stats.getCreatedAt()
                );
                contributorView.add(sanitizedCopy);
            }
        }
        return Collections.unmodifiableList(contributorView);
    }
}