package entityClasses;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/*******
 * <p> Title: CuratorAIService Utility Class. </p>
 *
 * <p> Description: Deterministic, offline-capable local NLP and heuristic engine implementing
 * TP3 Curator Epic 1 (US-S1.1 Keyword and Synonym Extraction, US-S1.2 Tag Normalization,
 * US-S1.3 Enhanced Search Matching) and Curator Epic 2 (US-S2.1 Clarity and Structure
 * Suggestions, US-S2.2 Side-by-Side Refinement Audit Record). </p>
 *
 * <p> Architectural Rationale: Implemented as a stateless local service without external
 * API key dependencies (preventing CWE-798 hardcoded secrets and network outages during
 * offline grading or live Execution Screencasts). </p>
 *
 * <p> Validation and Test Traceability (Rubric 5.3.4): Validated by JUnit 5 test suite
 * {@code testing.CuratorEpics12JUnitTest} ({@code testExtractSuggestedTagsAndSynonyms},
 * {@code testNormalizeTagListDeduplicatesAndCleans}, {@code testEnhancedSearchMatchesApprovedTags},
 * {@code testAnalyzeClarityDetectsMissingStructureAndVaguePhrases}, and
 * {@code testGenerateRefinedDraftPreservesOriginalContext}) and Manual Tests MT-01 and MT-02
 * in {@code Manual Tests.pdf}. </p>
 *
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 *
 * @author Pranjal Singh
 * @version 1.00    2026-11-29 TP3 Epic 1 and Epic 2 Local AI Curation Service
 */
public class CuratorAIService {

    /** Common English stop-words excluded from automatic keyword extraction. */
    private static final Set<String> STOP_WORDS = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            "the", "and", "for", "with", "that", "this", "from", "were", "have", "has",
            "had", "into", "when", "then", "than", "also", "been", "being", "about", "after",
            "before", "because", "while", "where", "which", "their", "there", "these", "those",
            "should", "would", "could", "using", "used", "make", "made", "more", "some", "very",
            "just", "only", "over", "under", "your", "our", "they", "them", "will", "into", "onto"
    )));

    /**
     * Domain-specific software engineering synonym dictionary used to bridge vocabulary gaps
     * when viewers search using terms not literally present in the lesson text (US-S1.1).
     */
    private static final Map<String, List<String>> DOMAIN_SYNONYMS = buildSynonymMap();

    /** Vague, non-actionable phrases flagged during Epic 2 clarity analysis (US-S2.1). */
    private static final List<String> VAGUE_PHRASES = Collections.unmodifiableList(Arrays.asList(
            "it broke", "didn't work", "did not work", "doesn't work", "stuff",
            "things", "somehow", "fixed it", "went wrong", "weird error", "bad code"
    ));

    /** Private constructor enforcing non-instantiable utility pattern per Foundations conventions. */
    private CuratorAIService() {
    }

    /**
     * Immutable data transfer object capturing an Epic 2 side-by-side refinement audit entry (US-S2.2).
     */
    public static class RefinementAuditRecord {

        private final int id;
        private final int lessonId;
        private final String originalTitle;
        private final String originalDescription;
        private final String refinedTitle;
        private final String refinedDescription;
        private final String curatorUsername;
        private final long editedAt;

        /**
         * Constructs a RefinementAuditRecord representing a committed curator edit.
         *
         * @param id primary key ID (-1 before database insert)
         * @param lessonId target LessonLearned ID
         * @param originalTitle contributor's original title before refinement
         * @param originalDescription contributor's original description before refinement
         * @param refinedTitle curator's refined title
         * @param refinedDescription curator's refined description
         * @param curatorUsername username of the curator who committed the edit
         * @param editedAt epoch timestamp in milliseconds
         */
        public RefinementAuditRecord(int id, int lessonId, String originalTitle, String originalDescription,
                                     String refinedTitle, String refinedDescription,
                                     String curatorUsername, long editedAt) {
            this.id = id;
            this.lessonId = lessonId;
            this.originalTitle = originalTitle != null ? originalTitle : "";
            this.originalDescription = originalDescription != null ? originalDescription : "";
            this.refinedTitle = refinedTitle != null ? refinedTitle : "";
            this.refinedDescription = refinedDescription != null ? refinedDescription : "";
            this.curatorUsername = curatorUsername != null ? curatorUsername.trim() : "Curator";
            this.editedAt = editedAt;
        }

        /** @return audit record primary key ID */
        public int getId() { return id; }

        /** @return target lesson ID */
        public int getLessonId() { return lessonId; }

        /** @return original title before refinement */
        public String getOriginalTitle() { return originalTitle; }

        /** @return original description before refinement */
        public String getOriginalDescription() { return originalDescription; }

        /** @return refined title committed by curator */
        public String getRefinedTitle() { return refinedTitle; }

        /** @return refined description committed by curator */
        public String getRefinedDescription() { return refinedDescription; }

        /** @return curator username who committed the refinement */
        public String getCuratorUsername() { return curatorUsername; }

        /** @return epoch timestamp in milliseconds */
        public long getEditedAt() { return editedAt; }
    }

    // =========================================================================
    // EPIC 1: AI-ASSISTED SEARCH TERM & TAG GENERATION (US-S1.1, US-S1.2, US-S1.3)
    // =========================================================================

    /**
     * Analyzes a {@link LessonLearned} entry and generates a deduplicated list of suggested
     * search keywords, technical tags, and semantic synonyms (US-S1.1).
     *
     * <p> WHY: Combining direct token extraction with curated domain synonym expansion enables
     * viewers to discover lessons even when their query terms do not literally appear in the
     * original lesson text. </p>
     *
     * <p> Validated by: {@code CuratorEpics12JUnitTest.testExtractSuggestedTagsAndSynonyms()}. </p>
     *
     * @param lesson the LessonLearned entity to analyze
     * @return ordered list of suggested lowercase search terms (empty list if lesson is null)
     */
    public static List<String> extractSuggestedTags(LessonLearned lesson) {
        if (lesson == null) {
            return Collections.emptyList();
        }

        Set<String> suggested = new LinkedHashSet<>();

        // Always include the lesson's technical category as a baseline tag
        if (lesson.getCategory() != null && !lesson.getCategory().trim().isEmpty()) {
            String catLower = lesson.getCategory().trim().toLowerCase(Locale.ROOT);
            suggested.add(catLower);
            addSynonymsIfPresent(catLower, suggested);
        }

        String combinedText = ((lesson.getTitle() != null ? lesson.getTitle() : "") + " "
                + (lesson.getDescription() != null ? lesson.getDescription() : "")).toLowerCase(Locale.ROOT);

        // Tokenize on non-alphanumeric boundaries while preserving technical terms like h2, sql, cwe89
        String[] rawTokens = combinedText.split("[^a-z0-9]+");
        for (String token : rawTokens) {
            if (token.isEmpty() || STOP_WORDS.contains(token)) {
                continue;
            }
            // Keep recognized short technical acronyms (ui, db, h2, qa) or meaningful words (>= 3 chars)
            if (token.length() >= 3 || DOMAIN_SYNONYMS.containsKey(token)) {
                suggested.add(token);
                addSynonymsIfPresent(token, suggested);
            }
            // Cap suggestions to keep tags focused and avoid search noise
            if (suggested.size() >= 14) {
                break;
            }
        }

        return new ArrayList<>(suggested);
    }

    /**
     * Normalizes a curator-edited comma-separated tag string by trimming whitespace,
     * lowercasing, removing empty entries, and deduplicating while preserving order (US-S1.2).
     *
     * <p> Validated by: {@code CuratorEpics12JUnitTest.testNormalizeTagListDeduplicatesAndCleans()}. </p>
     *
     * @param rawTagsCsv comma-separated tag string entered or edited by a curator
     * @return clean, deduplicated comma-separated tag string
     */
    public static String normalizeTagList(String rawTagsCsv) {
        if (rawTagsCsv == null || rawTagsCsv.trim().isEmpty()) {
            return "";
        }
        Set<String> cleanTags = new LinkedHashSet<>();
        String[] parts = rawTagsCsv.split(",");
        for (String part : parts) {
            String cleaned = part.trim().toLowerCase(Locale.ROOT);
            if (!cleaned.isEmpty()) {
                cleanTags.add(cleaned);
            }
        }
        return String.join(", ", cleanTags);
    }

    /**
     * Evaluates whether a lesson matches a user's search query across its title, description,
     * category, OR its curator-approved search tag list (US-S1.3).
     *
     * <p> WHY: Querying both body text and curator-approved semantic tags satisfies US-S1.3
     * so viewers find relevant lessons even when exact words are absent from the body. </p>
     *
     * <p> Validated by: {@code CuratorEpics12JUnitTest.testEnhancedSearchMatchesApprovedTags()}. </p>
     *
     * @param lesson target LessonLearned entry
     * @param approvedTagsCsv curator-approved comma-separated tags for this lesson (may be null/empty)
     * @param query search query entered by a viewer or staff member
     * @return true if the query is blank or matches title, description, category, or approved tags
     */
    public static boolean matchesEnhancedSearch(LessonLearned lesson, String approvedTagsCsv, String query) {
        if (lesson == null) {
            return false;
        }
        if (query == null || query.trim().isEmpty()) {
            return true;
        }

        String needle = query.trim().toLowerCase(Locale.ROOT);
        String title = lesson.getTitle() != null ? lesson.getTitle().toLowerCase(Locale.ROOT) : "";
        String desc = lesson.getDescription() != null ? lesson.getDescription().toLowerCase(Locale.ROOT) : "";
        String cat = lesson.getCategory() != null ? lesson.getCategory().toLowerCase(Locale.ROOT) : "";
        String tags = approvedTagsCsv != null ? approvedTagsCsv.toLowerCase(Locale.ROOT) : "";

        return title.contains(needle)
                || desc.contains(needle)
                || cat.contains(needle)
                || tags.contains(needle);
    }

    // =========================================================================
    // EPIC 2: AI-ASSISTED LESSON REFINEMENT & CLARITY ENHANCEMENT (US-S2.1, US-S2.2)
    // =========================================================================

    /**
     * Analyzes a lesson's title and description for structural completeness, vague wording,
     * and clarity issues, returning actionable curator suggestions (US-S2.1).
     *
     * <p> Validated by: {@code CuratorEpics12JUnitTest.testAnalyzeClarityDetectsMissingStructureAndVaguePhrases()}. </p>
     *
     * @param lesson target LessonLearned entry to evaluate
     * @return list of concrete clarity and formatting suggestions
     */
    public static List<String> analyzeClarity(LessonLearned lesson) {
        if (lesson == null) {
            return Collections.singletonList("No lesson selected for clarity analysis.");
        }

        List<String> suggestions = new ArrayList<>();
        String title = lesson.getTitle() != null ? lesson.getTitle().trim() : "";
        String desc = lesson.getDescription() != null ? lesson.getDescription().trim() : "";
        String descLower = desc.toLowerCase(Locale.ROOT);

        // 1. Title specificity check
        if (title.length() < 12) {
            suggestions.add("Title Clarity: Expand the title to include the affected module and failure/outcome context.");
        }
        if (!title.isEmpty() && !Character.isUpperCase(title.charAt(0))) {
            suggestions.add("Title Formatting: Capitalize the first letter of the lesson title.");
        }

        // 2. Structural section checks (Context, Root Cause, Resolution)
        if (!descLower.contains("context") && !descLower.contains("during") && !descLower.contains("when")) {
            suggestions.add("Missing [Context]: State what workflow or sprint task was underway when the issue occurred.");
        }
        if (!descLower.contains("cause") && !descLower.contains("because") && !descLower.contains("due to")) {
            suggestions.add("Missing [Root Cause]: Explain the underlying technical root cause rather than only the surface symptom.");
        }
        if (!descLower.contains("resolution") && !descLower.contains("fix") && !descLower.contains("solution")
                && !descLower.contains("prevent")) {
            suggestions.add("Missing [Resolution]: Add a concrete, repeatable action future teams can apply to prevent recurrence.");
        }

        // 3. Vague phrasing detection
        for (String vague : VAGUE_PHRASES) {
            if (descLower.contains(vague)) {
                suggestions.add("Vague Phrase Detected (\"" + vague + "\"): Replace with the exact exception, method name, or measurable behavior.");
            }
        }

        // 4. Length / readability check
        if (desc.length() < 40) {
            suggestions.add("Low Detail Density: Description is under 40 characters; add concrete technical details for future readers.");
        }

        if (suggestions.isEmpty()) {
            suggestions.add("High Clarity: Lesson includes clear context, root cause, and actionable resolution details.");
        }

        return suggestions;
    }

    /**
     * Generates a structured, curator-ready refined description draft that preserves the
     * contributor's original text while adding clear section headers and formatting (US-S2.1).
     *
     * <p> WHY: Preserving the contributor's original technical content inside a structured
     * template prevents hallucinated facts while letting the curator edit cleanly in the
     * side-by-side diff view (US-S2.2). </p>
     *
     * <p> Validated by: {@code CuratorEpics12JUnitTest.testGenerateRefinedDraftPreservesOriginalContext()}. </p>
     *
     * @param lesson target LessonLearned entry
     * @return formatted refined description draft (clamped safely within the 1000-char limit)
     */
    public static String generateRefinedDraft(LessonLearned lesson) {
        if (lesson == null) {
            return "";
        }

        String rawDesc = lesson.getDescription() != null ? lesson.getDescription().trim() : "";
        String category = (lesson.getCategory() != null && !lesson.getCategory().trim().isEmpty())
                ? lesson.getCategory().trim()
                : "General";

        // Normalize common vague phrases into clearer prompts
        String polished = rawDesc
                .replaceAll("(?i)\\bit broke\\b", "the component failed at runtime")
                .replaceAll("(?i)\\bdidn't work\\b", "did not execute as expected")
                .replaceAll("(?i)\\bdid not work\\b", "did not execute as expected");

        if (!polished.isEmpty() && !polished.endsWith(".") && !polished.endsWith("!") && !polished.endsWith("?")) {
            polished = polished + ".";
        }

        // If already structured with [Context] and [Resolution], return polished text directly
        String lower = polished.toLowerCase(Locale.ROOT);
        if (lower.contains("[context]") && lower.contains("[resolution]")) {
            return clampLength(polished, 1000);
        }

        String structured = "[Context - " + category + "] " + polished + "\n"
                + "[Root Cause] Verify the underlying technical defect or boundary condition.\n"
                + "[Resolution] Apply defensive validation and add an automated JUnit regression test.";

        return clampLength(structured, 1000);
    }

    /**
     * Suggests a clean, properly capitalized title prefixed with the lesson category if missing.
     *
     * @param lesson target LessonLearned entry
     * @return refined title string clamped to the 64-character LessonValidation ceiling
     */
    public static String generateRefinedTitle(LessonLearned lesson) {
        if (lesson == null || lesson.getTitle() == null) {
            return "";
        }
        String rawTitle = lesson.getTitle().trim();
        if (rawTitle.isEmpty()) {
            return "";
        }
        String capitalized = Character.toUpperCase(rawTitle.charAt(0)) + rawTitle.substring(1);
        String category = (lesson.getCategory() != null) ? lesson.getCategory().trim() : "";

        if (!category.isEmpty() && !capitalized.toLowerCase(Locale.ROOT).contains(category.toLowerCase(Locale.ROOT))) {
            String prefixed = category + ": " + capitalized;
            if (prefixed.length() <= 64) {
                return prefixed;
            }
        }
        return clampLength(capitalized, 64);
    }

    // =========================================================================
    // PRIVATE HELPERS
    // =========================================================================

    private static void addSynonymsIfPresent(String token, Set<String> target) {
        List<String> syns = DOMAIN_SYNONYMS.get(token);
        if (syns != null) {
            target.addAll(syns);
        }
    }

    private static String clampLength(String text, int maxLen) {
        if (text == null || text.length() <= maxLen) {
            return text != null ? text : "";
        }
        return text.substring(0, maxLen).trim();
    }

    private static Map<String, List<String>> buildSynonymMap() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put("h2", Arrays.asList("database", "sql", "jdbc", "persistence"));
        map.put("sql", Arrays.asList("database", "query", "preparedstatement", "sqli"));
        map.put("database", Arrays.asList("h2", "sql", "jdbc", "schema", "dao"));
        map.put("preparedstatement", Arrays.asList("sql", "security", "cwe-89", "injection"));
        map.put("javafx", Arrays.asList("gui", "ui", "tableview", "layout", "stage"));
        map.put("gui", Arrays.asList("javafx", "ui", "interface", "mvc", "view"));
        map.put("tableview", Arrays.asList("javafx", "lambda", "binding", "reflection"));
        map.put("junit", Arrays.asList("testing", "unit-test", "coverage", "qa", "regression"));
        map.put("testing", Arrays.asList("junit", "verification", "qa", "boundary"));
        map.put("security", Arrays.asList("rbac", "validation", "cwe", "owasp", "authorization"));
        map.put("lock", Arrays.asList("readonly", "moderation", "governance", "curator"));
        map.put("architecture", Arrays.asList("mvc", "design", "uml", "decoupling"));
        map.put("exception", Arrays.asList("error", "crash", "try-catch", "handling"));
        map.put("sqlexception", Arrays.asList("database", "error", "jdbc", "try-catch"));
        return Collections.unmodifiableMap(map);
    }
}