package testing;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import entityClasses.LessonLearned;
import entityClasses.LessonLearnedList;
import guiContributor.ModelContributorHome;

/*******
 * <p> Title: ModelContributorHomeTest Class. </p>
 *
 * <p> Description: JUnit 5 test suite validating TP3 Epic 6 (AI-Assisted Interactive
 * Lesson Authoring) across {@link ModelContributorHome#evaluateCompleteness(String, String, String)},
 * {@link ModelContributorHome#suggestImprovements(String, String)}, and
 * {@link ModelContributorHome#findSimilarLessons(String, String, String, LessonLearnedList, int)}. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Gauri Taneja
 * @version 1.00    2026-12-02 Initial JUnit 5 test suite for TP3 Epic 6
 */
public class ModelContributorHomeTest {

	private LessonLearnedList existingLessons;

	public ModelContributorHomeTest() {
	}

	@BeforeEach
	public void setUp() {
		existingLessons = new LessonLearnedList();
		existingLessons.addLesson(new LessonLearned(
			101,
			"H2 Database File Lock Fix",
			"When H2 throws a file lock error on startup, close stale connections to resolve the issue.",
			"Gauri",
			"Database",
			1732900000000L
		));
		existingLessons.addLesson(new LessonLearned(
			102,
			"JavaFX TableView Refresh Pattern",
			"During UI updates, wrap cell factories cleanly so rows render without reflection errors.",
			"Pranjal",
			"GUI",
			1732900001000L
		));
		existingLessons.addLesson(new LessonLearned(
			103,
			"MVC Singleton Stage Routing",
			"Keep controller methods static and reuse the primary stage when switching architecture views.",
			"Junbo",
			"Architecture",
			1732900002000L
		));
	}

	@Test
	@DisplayName("evaluateCompleteness flags missing title, placeholder category, and empty description")
	public void testEvaluateCompletenessMissingFields() {
		List<String> prompts = ModelContributorHome.evaluateCompleteness("", "Select Category", "   ");

		assertEquals(3, prompts.size());
		assertTrue(prompts.get(0).startsWith("[REQUIRED] Title"));
		assertTrue(prompts.get(1).startsWith("[REQUIRED] Category"));
		assertTrue(prompts.get(2).startsWith("[REQUIRED] Description"));
	}

	@Test
	@DisplayName("evaluateCompleteness suggests expanding short title and adding context/resolution cues")
	public void testEvaluateCompletenessMissingCues() {
		List<String> prompts = ModelContributorHome.evaluateCompleteness(
			"DB Note",
			"Database",
			"We adjusted the connection settings in the module."
		);

		assertTrue(prompts.stream().anyMatch(p -> p.contains("Expand the title")));
		assertTrue(prompts.stream().anyMatch(p -> p.contains("Add more detail")));
		assertTrue(prompts.stream().anyMatch(p -> p.contains("problem context")));
		assertTrue(prompts.stream().anyMatch(p -> p.contains("resolution or recommended takeaway")));
	}

	@Test
	@DisplayName("evaluateCompleteness returns empty list for a well-formed, complete draft")
	public void testEvaluateCompletenessCompleteDraft() {
		List<String> prompts = ModelContributorHome.evaluateCompleteness(
			"H2 Connection Shutdown Handling",
			"Database",
			"When the app exited abruptly, an H2 file lock error occurred on restart. "
				+ "We fixed this by closing the JDBC connection in stop() to prevent stale locks."
		);

		assertTrue(prompts.isEmpty(), "Complete draft should not trigger any completeness prompts");
	}

	@Test
	@DisplayName("suggestImprovements detects all-caps title, long single paragraph, and missing punctuation")
	public void testSuggestImprovementsFlagsFormattingIssues() {
		String longNoBreak = "This single paragraph ".repeat(14).trim(); // > 250 chars, no newline, no ending punctuation
		List<String> tips = ModelContributorHome.suggestImprovements("ALL CAPS TITLE", longNoBreak);

		assertEquals(3, tips.size());
		assertTrue(tips.stream().anyMatch(t -> t.contains("all-caps")));
		assertTrue(tips.stream().anyMatch(t -> t.contains("Break long single-paragraph")));
		assertTrue(tips.stream().anyMatch(t -> t.contains("clear punctuation")));
	}

	@Test
	@DisplayName("suggestImprovements accepts multi-line descriptions ending with punctuation")
	public void testSuggestImprovementsMultilinePunctuation() {
		String multiline = "Step 1: Reproduce the H2 lock error.\nStep 2: Close the connection cleanly.";
		List<String> tips = ModelContributorHome.suggestImprovements("H2 Lock Resolution", multiline);

		assertTrue(tips.isEmpty(), "Multi-line description ending with '.' should not trigger punctuation tip");
	}

	@Test
	@DisplayName("findSimilarLessons ranks overlapping lessons and ignores zero-overlap same-category lessons")
	public void testFindSimilarLessonsRelevanceAndZeroOverlapGuard() {
		List<LessonLearned> matches = ModelContributorHome.findSimilarLessons(
			"H2 Startup Lock Error",
			"Database",
			"Resolving H2 database file lock errors during startup.",
			existingLessons,
			3
		);

		assertEquals(1, matches.size());
		assertEquals(101, matches.get(0).getId());

		// Unrelated draft in the same "Architecture" category must not match #103 with 0 token overlap
		List<LessonLearned> unrelatedSameCat = ModelContributorHome.findSimilarLessons(
			"Banana Smoothie Recipe",
			"Architecture",
			"Blend frozen fruit with yogurt for breakfast.",
			existingLessons,
			3
		);

		assertTrue(unrelatedSameCat.isEmpty(), "Zero token overlap should not match solely via category boost");
	}

	@Test
	@DisplayName("findSimilarLessons excludes current lesson ID and handles null/empty inputs")
	public void testFindSimilarLessonsExcludeIdAndNullSafety() {
		List<LessonLearned> withoutSelf = ModelContributorHome.findSimilarLessons(
			"H2 Database File Lock Fix",
			"Database",
			"When H2 throws a file lock error on startup, close stale connections to resolve the issue.",
			existingLessons,
			3,
			101
		);

		assertTrue(withoutSelf.stream().noneMatch(l -> l.getId() == 101));
		assertTrue(ModelContributorHome.findSimilarLessons("", "Database", "", existingLessons, 3).isEmpty());
		assertTrue(ModelContributorHome.findSimilarLessons("Title", "Database", "Desc", null, 3).isEmpty());
		assertTrue(ModelContributorHome.findSimilarLessons("Title", "Database", "Desc", existingLessons, 0).isEmpty());
	}
}