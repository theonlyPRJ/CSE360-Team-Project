package guiContributor;

import entityClasses.LessonLearned;
import entityClasses.LessonLearnedList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/*******
 * <p> Title: ModelContributorHome Class. </p>
 *
 * <p> Description: The Contributor Home Page Model. Implements Epic 6 (AI-Assisted
 * Interactive Lesson Authoring) by providing writing-assistance tips, draft
 * completeness prompts, and similar-lesson lookup utilities during lesson drafting. </p>
 *
 * <p> Structure &amp; Interfaces: Exposes stateless helper methods invoked by
 * {@code ControllerContributorHome} and {@code ViewContributorHome} without mutating
 * JavaFX UI controls directly. </p>
 *
 * <p> Data Used &amp; Produced: Consumes drafted title, category, description, and
 * {@code entityClasses.LessonLearnedList}; produces {@code List&lt;String&gt;} prompts/tips
 * and ranked {@code List&lt;LessonLearned&gt;} matches. </p>
 *
 * <p> Validation: Validated by {@code testing.ModelContributorHomeTest} and manual
 * UI tests {@code MT-E6-01} and {@code MT-E6-02}. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 *
 * @author Lynn Robert Carter
 * @author Gauri Taneja (Epic 6 Implementation)
 *
 * @version 1.00		2025-08-15 Initial version
 * @version 1.01		2025-09-13 Updated JavaDoc description
 * @version 2.00		2026-11-29 Implemented Epic 6 writing assistant, completeness prompts, and similar lesson lookup
 * @version 2.01		2026-12-02 Fixed multi-line punctuation check, zero-overlap category boost, and self-match exclusion
 */
public class ModelContributorHome {

	private static final Set<String> STOP_WORDS = Set.of(
		"a", "an", "and", "are", "as", "at", "be", "by", "for", "from",
		"in", "is", "it", "of", "on", "or", "that", "the", "this", "to", "was", "with"
	);

	private static final List<String> CONTEXT_CUES = List.of(
		"issue", "problem", "error", "bug", "when", "during", "cause", "context", "failed"
	);

	private static final List<String> RESOLUTION_CUES = List.of(
		"fix", "fixed", "solution", "resolved", "learned", "recommend", "avoid", "should", "prevent"
	);

	/*******
	 * <p> Method: evaluateCompleteness </p>
	 *
	 * <p> Description: Evaluates a lesson draft beyond basic length checks and returns
	 * actionable completeness prompts for missing context, resolution, or fields. </p>
	 *
	 * <p> Validation: Validated by {@code ModelContributorHomeTest.testEvaluateCompleteness*}
	 * and Manual Test {@code MT-E6-01}. </p>
	 *
	 * @param title       drafted lesson title
	 * @param category    selected lesson category
	 * @param description drafted lesson description
	 * @return unmodifiable list of completeness prompt strings (empty when complete)
	 */
	public static List<String> evaluateCompleteness(
			String title, String category, String description) {
		List<String> prompts = new ArrayList<>();

		String cleanTitle = title == null ? "" : title.trim();
		String cleanCategory = category == null ? "" : category.trim();
		String cleanDesc = description == null ? "" : description.trim();

		if (cleanTitle.isEmpty()) {
			prompts.add("[REQUIRED] Title: Add a concise title summarizing the lesson.");
		} else if (cleanTitle.length() < 10) {
			prompts.add("[SUGGESTION] Title: Expand the title (10+ characters) so peers can scan the topic.");
		}

		if (cleanCategory.isEmpty() || "Select Category".equalsIgnoreCase(cleanCategory)) {
			prompts.add("[REQUIRED] Category: Choose a specific category before submitting.");
		}

		// WHY: Deterministic keyword-group heuristics run offline with zero API latency
		// and produce repeatable JUnit assertions compared to external LLM API calls.
		if (cleanDesc.isEmpty()) {
			prompts.add("[REQUIRED] Description: Describe what happened, the root cause, and the takeaway.");
		} else {
			if (cleanDesc.length() < 60) {
				prompts.add("[SUGGESTION] Description: Add more detail (60+ characters) to explain the scenario.");
			}
			String lowerDesc = cleanDesc.toLowerCase(Locale.ROOT);
			if (!containsAnyCue(lowerDesc, CONTEXT_CUES)) {
				prompts.add("[SUGGESTION] Description: Clarify the problem context or what triggered the issue.");
			}
			if (!containsAnyCue(lowerDesc, RESOLUTION_CUES)) {
				prompts.add("[SUGGESTION] Description: Include the resolution or recommended takeaway for future teams.");
			}
		}

		return Collections.unmodifiableList(prompts);
	}

	/*******
	 * <p> Method: suggestImprovements </p>
	 *
	 * <p> Description: Generates non-destructive writing improvement tips for a contributor
	 * draft (title casing, paragraph formatting, and punctuation). </p>
	 *
	 * <p> Validation: Validated by {@code ModelContributorHomeTest.testSuggestImprovements*}. </p>
	 *
	 * @param title       drafted lesson title
	 * @param description drafted lesson description
	 * @return unmodifiable list of short writing tips
	 */
	public static List<String> suggestImprovements(String title, String description) {
		List<String> tips = new ArrayList<>();

		// WHY: Returning read-only tips instead of auto-rewriting text preserves
		// contributor authorship and avoids resetting cursor positions in JavaFX TextArea.
		String cleanTitle = title == null ? "" : title.trim();
		String cleanDesc = description == null ? "" : description.trim();

		if (!cleanTitle.isEmpty() && cleanTitle.equals(cleanTitle.toUpperCase(Locale.ROOT))
				&& cleanTitle.chars().anyMatch(Character::isLetter)) {
			tips.add("Use sentence or title case instead of all-caps for the lesson title.");
		}

		if (!cleanDesc.isEmpty() && cleanDesc.length() > 250 && !cleanDesc.contains("\n")) {
			tips.add("Break long single-paragraph descriptions into short steps or bullet points.");
		}

		if (!cleanDesc.isEmpty()) {
			char lastChar = cleanDesc.charAt(cleanDesc.length() - 1);
			if (lastChar != '.' && lastChar != '!' && lastChar != '?') {
				tips.add("End your description with clear punctuation for readability.");
			}
		}

		return Collections.unmodifiableList(tips);
	}

	/*******
	 * <p> Method: findSimilarLessons </p>
	 *
	 * <p> Description: Finds existing lessons similar to the current draft using normalized
	 * token overlap (Jaccard similarity) plus a category-match boost. </p>
	 *
	 * <p> Validation: Validated by {@code ModelContributorHomeTest.testFindSimilarLessons*}
	 * and Manual Test {@code MT-E6-02}. </p>
	 *
	 * @param draftTitle       drafted lesson title
	 * @param draftCategory    drafted lesson category
	 * @param draftDescription drafted lesson description
	 * @param existingLessons  repository list of existing lessons
	 * @param maxResults       maximum number of matches to return
	 * @return ranked list of similar {@code LessonLearned} items
	 */
	public static List<LessonLearned> findSimilarLessons(
			String draftTitle,
			String draftCategory,
			String draftDescription,
			LessonLearnedList existingLessons,
			int maxResults) {
		return findSimilarLessons(draftTitle, draftCategory, draftDescription, existingLessons, maxResults, -1);
	}

	/*******
	 * <p> Method: findSimilarLessons </p>
	 *
	 * <p> Description: Overload that excludes a specific lesson ID (e.g., the record currently
	 * being edited) so contributors do not see their own lesson listed as a duplicate. </p>
	 *
	 * @param draftTitle       drafted lesson title
	 * @param draftCategory    drafted lesson category
	 * @param draftDescription drafted lesson description
	 * @param existingLessons  repository list of existing lessons
	 * @param maxResults       maximum number of matches to return
	 * @param excludeLessonId  lesson ID to exclude from results (or &lt;= 0 to include all)
	 * @return ranked list of similar {@code LessonLearned} items
	 */
	public static List<LessonLearned> findSimilarLessons(
			String draftTitle,
			String draftCategory,
			String draftDescription,
			LessonLearnedList existingLessons,
			int maxResults,
			int excludeLessonId) {
		if (existingLessons == null || maxResults <= 0) {
			return Collections.emptyList();
		}

		Set<String> draftTokens = tokenize(
			(draftTitle == null ? "" : draftTitle) + " " + (draftDescription == null ? "" : draftDescription));
		if (draftTokens.isEmpty()) {
			return Collections.emptyList();
		}

		List<LessonLearned> allLessons = existingLessons.getAllLessons();
		if (allLessons == null || allLessons.isEmpty()) {
			return Collections.emptyList();
		}

		// WHY: In-memory Jaccard token similarity with stop-word removal handles
		// reordered words without needing external embeddings or SQL full-text indexes.
		List<ScoredLesson> scored = new ArrayList<>();
		String cleanCategory = draftCategory == null ? "" : draftCategory.trim();

		for (LessonLearned lesson : allLessons) {
			if (lesson == null || (excludeLessonId > 0 && lesson.getId() == excludeLessonId)) {
				continue;
			}
			Set<String> lessonTokens = tokenize(
				(lesson.getTitle() == null ? "" : lesson.getTitle()) + " "
				+ (lesson.getDescription() == null ? "" : lesson.getDescription()));

			double overlap = jaccard(draftTokens, lessonTokens);
			// Require actual token overlap before applying a category boost so unrelated
			// lessons in the same category do not appear as false positives.
			if (overlap <= 0.0) {
				continue;
			}

			double score = overlap;
			if (!cleanCategory.isEmpty()
					&& lesson.getCategory() != null
					&& cleanCategory.equalsIgnoreCase(lesson.getCategory().trim())) {
				score += 0.15;
			}

			if (score >= 0.10) {
				scored.add(new ScoredLesson(lesson, score));
			}
		}

		scored.sort(Comparator.comparingDouble((ScoredLesson s) -> s.score).reversed());

		List<LessonLearned> results = new ArrayList<>();
		for (int i = 0; i < Math.min(maxResults, scored.size()); i++) {
			results.add(scored.get(i).lesson);
		}
		return Collections.unmodifiableList(results);
	}

	private static boolean containsAnyCue(String lowerText, List<String> cues) {
		for (String cue : cues) {
			if (lowerText.contains(cue)) {
				return true;
			}
		}
		return false;
	}

	private static Set<String> tokenize(String text) {
		Set<String> tokens = new HashSet<>();
		if (text == null || text.isBlank()) {
			return tokens;
		}
		String[] parts = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ").split("\\s+");
		for (String part : parts) {
			if (part.length() > 1 && !STOP_WORDS.contains(part)) {
				tokens.add(part);
			}
		}
		return tokens;
	}

	private static double jaccard(Set<String> a, Set<String> b) {
		if (a.isEmpty() || b.isEmpty()) {
			return 0.0;
		}
		int intersection = 0;
		for (String token : a) {
			if (b.contains(token)) {
				intersection++;
			}
		}
		int union = a.size() + b.size() - intersection;
		return union == 0 ? 0.0 : (double) intersection / union;
	}

	private static class ScoredLesson {
		final LessonLearned lesson;
		final double score;

		ScoredLesson(LessonLearned lesson, double score) {
			this.lesson = lesson;
			this.score = score;
		}
	}
}