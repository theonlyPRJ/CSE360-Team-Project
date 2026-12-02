package guiViewer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import entityClasses.LessonLearned;

/*******
 * <p> Title: ModelViewerHome Class. </p>
 *
 * <p> Description: Model layer for the Phase 3 Lessons-Learned Viewer role. Manages the
 * read-only master list of all lessons learned, the active keyword/category search subset,
 * the curator-approved search tag cache (US-S1.3), and the currently selected lesson for
 * detailed exploration. </p>
 *
 * <p> Requirement Traceability:
 * 1) Viewer Story 1: See a list of all lessons learned.
 * 2) Viewer Story 2 and US-S1.3: Keyword search matching body text and approved search tags.
 * 3) Viewer Story 3: Explore a specific lesson from the full list or search results. </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Validated by JUnit 5 test suite
 * {@code testing.ViewerPhase3JUnitTest} ({@code testViewAllLessonsReturnsUnmodifiableList},
 * {@code testKeywordSearchMatchesTitleDescriptionAndApprovedTags},
 * {@code testKeywordSearchZeroMatchesAndBlankReset},
 * {@code testCategoryFilterCombinedWithKeywordSearch}, and
 * {@code testExploreLessonFromFullListAndSearchResults}). </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh, Junbo You
 * @version 3.00    2026-11-30 TP3 Viewer Phase 3 MVC Model
 */
public class ModelViewerHome {

    /** Master read-only snapshot of all lessons learned in the system. */
    private final List<LessonLearned> allLessons = new ArrayList<>();

    /** Active working subset returned by the most recent keyword/category search. */
    private final List<LessonLearned> currentMatches = new ArrayList<>();

    /** Cache mapping lessonId to curator-approved comma-separated search tags (US-S1.3). */
    private final Map<Integer, String> approvedTagsMap = new LinkedHashMap<>();

    /** Currently selected lesson being explored in detail by the viewer. */
    private LessonLearned selectedLesson = null;

    /**
     * Default constructor initializing empty Viewer collections.
     */
    public ModelViewerHome() {
    }

    /**
     * Replaces the master list of lessons and resets the active search matches to show all lessons.
     *
     * <p> Requirement Trace: Viewer Story 1 (see a list of all lessons learned). </p>
     * <p> Validated by: {@code ViewerPhase3JUnitTest.testViewAllLessonsReturnsUnmodifiableList()}. </p>
     *
     * @param lessons list of persistent lessons loaded from the database
     */
    public void setAllLessons(List<LessonLearned> lessons) {
        allLessons.clear();
        if (lessons != null) {
            for (LessonLearned lesson : lessons) {
                if (lesson != null) {
                    allLessons.add(lesson);
                }
            }
        }
        currentMatches.clear();
        currentMatches.addAll(allLessons);
    }

    /**
     * Updates the curator-approved search tag map used during enhanced keyword searches (US-S1.3).
     *
     * @param tagsMap map of lessonId to approved tag CSV strings
     */
    public void setApprovedTagsMap(Map<Integer, String> tagsMap) {
        approvedTagsMap.clear();
        if (tagsMap != null) {
            approvedTagsMap.putAll(tagsMap);
        }
    }

    /**
     * Returns the curator-approved search tags for a specific lesson ID.
     *
     * @param lessonId primary key ID of the lesson
     * @return approved tags string, or empty string if none exist
     */
    public String getApprovedTagsForLesson(int lessonId) {
        return approvedTagsMap.getOrDefault(lessonId, "");
    }

    /**
     * Returns an unmodifiable view of all lessons learned (Viewer Story 1).
     *
     * <p> WHY: Wrapping with Collections.unmodifiableList guarantees the read-only Viewer role
     * cannot accidentally mutate the master collection outside controlled model methods. </p>
     *
     * @return unmodifiable list of all LessonLearned entries
     */
    public List<LessonLearned> getAllLessons() {
        return Collections.unmodifiableList(allLessons);
    }

    /**
     * Returns an unmodifiable view of the current search/filter matches (Viewer Story 2).
     *
     * @return unmodifiable list of matching LessonLearned entries
     */
    public List<LessonLearned> getCurrentMatches() {
        return Collections.unmodifiableList(currentMatches);
    }

    /**
     * Executes a keyword and optional category search across all lessons, matching against
     * lesson title, description, category, and curator-approved search tags (Viewer Story 2
     * and US-S1.3).
     *
     * <p> Validated by: {@code ViewerPhase3JUnitTest.testKeywordSearchMatchesTitleDescriptionAndApprovedTags()},
     * {@code ViewerPhase3JUnitTest.testKeywordSearchZeroMatchesAndBlankReset()}, and
     * {@code ViewerPhase3JUnitTest.testCategoryFilterCombinedWithKeywordSearch()}. </p>
     *
     * @param keyword search text entered by the viewer (blank returns all lessons in category)
     * @param category category filter ("All" or blank disables category filtering)
     * @return unmodifiable list of matching LessonLearned entries (may be empty)
     */
    public List<LessonLearned> searchLessons(String keyword, String category) {
        List<LessonLearned> matches = new ArrayList<>();
        boolean filterByCategory = category != null
                && !category.trim().isEmpty()
                && !"All".equalsIgnoreCase(category.trim());
        String targetCategory = filterByCategory ? category.trim() : "";

        for (LessonLearned lesson : allLessons) {
            if (filterByCategory) {
                String lessonCat = lesson.getCategory() != null ? lesson.getCategory().trim() : "";
                if (!lessonCat.equalsIgnoreCase(targetCategory)) {
                    continue;
                }
            }
            String approvedTags = approvedTagsMap.getOrDefault(lesson.getId(), "");
            if (matchesEnhancedSearch(lesson, approvedTags, keyword)) {
                matches.add(lesson);
            }
        }

        currentMatches.clear();
        currentMatches.addAll(matches);
        return getCurrentMatches();
    }

    /**
     * Helper method matching keyword against title, description, category, and approved tags.
     */
    private boolean matchesEnhancedSearch(LessonLearned lesson, String approvedTags, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return true;
        }
        String kw = keyword.trim().toLowerCase();
        String title = lesson.getTitle() != null ? lesson.getTitle().toLowerCase() : "";
        String desc = lesson.getDescription() != null ? lesson.getDescription().toLowerCase() : "";
        String cat = lesson.getCategory() != null ? lesson.getCategory().toLowerCase() : "";
        String tags = approvedTags != null ? approvedTags.toLowerCase() : "";

        return title.contains(kw) || desc.contains(kw) || cat.contains(kw) || tags.contains(kw);
    }

    /**
     * Locates a specific lesson by primary key ID from the master list so the viewer can
     * explore its full details regardless of whether it was clicked in the full list or a
     * filtered search subset (Viewer Story 3).
     *
     * <p> Validated by: {@code ViewerPhase3JUnitTest.testExploreLessonFromFullListAndSearchResults()}. </p>
     *
     * @param lessonId primary key ID of the lesson to explore
     * @return Optional containing the matched LessonLearned, or Optional.empty() if not found
     */
    public Optional<LessonLearned> selectLessonById(int lessonId) {
        for (LessonLearned lesson : allLessons) {
            if (lesson.getId() == lessonId) {
                this.selectedLesson = lesson;
                return Optional.of(lesson);
            }
        }
        this.selectedLesson = null;
        return Optional.empty();
    }

    /**
     * Sets the currently explored lesson directly from a TableView selection event.
     *
     * @param lesson selected LessonLearned entity (may be null)
     */
    public void setSelectedLesson(LessonLearned lesson) {
        this.selectedLesson = lesson;
    }

    /**
     * Returns the currently selected lesson being explored by the viewer.
     *
     * @return currently selected LessonLearned, or null if none selected
     */
    public LessonLearned getSelectedLesson() {
        return selectedLesson;
    }
}