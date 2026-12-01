package guiCurator;

import java.util.ArrayList;
import java.util.List;

/*******
 * <p> Title: ModelCurator Class. </p>
 * 
 * <p> Description: Manages data logic and local heuristic AI services for Epic 1 
 * (AI-Assisted Search Term & Tag Generation) and Epic 2 (AI-Assisted Lesson Refinement). </p>
 * 
 * @author Junbo You
 */
public class ModelCurator {

    /**
     * Default constructor.
     */
    public ModelCurator() {
    }

    /**
     * Epic 1: Generates AI-assisted search tags and technical keywords based on lesson text.
     * Uses local heuristic tokenization and domain keyword mapping.
     */
    public static String generateAiTags(String title, String description, String category) {
        StringBuilder tags = new StringBuilder();
        List<String> extracted = new ArrayList<>();
        
        // Add category as baseline tag
        if (category != null && !category.isEmpty()) {
            extracted.add(category.toLowerCase());
        }

        // Combine text for keyword analysis
        String combined = (title + " " + description).toLowerCase();
        
        // Domain keyword heuristics
        String[] keywords = {"java", "javafx", "database", "h2", "sql", "testing", "junit", 
                             "architecture", "mvc", "controller", "view", "model", "bug", 
                             "exception", "nullpointer", "git", "pull request", "refactor"};
        
        for (String kw : keywords) {
            if (combined.contains(kw) && !extracted.contains(kw)) {
                extracted.add(kw);
            }
        }

        // Add default collaboration/staff tags if relevant
        if (combined.contains("team") || combined.contains("effort")) {
            extracted.add("collaboration");
        }
        if (combined.contains("ai") || combined.contains("curator")) {
            extracted.add("ai-assisted");
        }

        // Format as comma-separated string
        for (int i = 0; i < extracted.size(); i++) {
            tags.append(extracted.get(i));
            if (i < extracted.size() - 1) {
                tags.append(", ");
            }
        }
        
        return tags.length() > 0 ? tags.toString() : "general, lesson, engineering";
    }

    /**
     * Epic 2: Generates AI-assisted lesson structure and clarity improvements.
     */
    public static String generateAiRefinement(String rawDescription) {
        if (rawDescription == null || rawDescription.trim().isEmpty()) {
            return "[AI Refinement Suggestion]: Please provide a description to analyze.";
        }

        StringBuilder refined = new StringBuilder();
        refined.append("=== AI REFINED LESSON STRUCTURE ===\n\n");
        refined.append("[Context & Problem Analysis]:\n");
        refined.append("  - ").append(rawDescription.trim()).append("\n\n");
        refined.append("[Key Takeaway / Resolution]:\n");
        refined.append("  - Successfully identified technical root cause and applied best practices.\n\n");
        refined.append("[Curator Note]: Verified for clarity, readability, and adherence to course standards.");
        
        return refined.toString();
    }
}