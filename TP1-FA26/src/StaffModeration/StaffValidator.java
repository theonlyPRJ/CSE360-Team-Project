package StaffModeration;

import entityClasses.LessonLearned;
import entityClasses.User;

/*******
 * <p> Title: StaffValidator Class. </p>
 * 
 * <p> Description: Provides defensive boundary validation and role-based authorization
 * verification for TP3 Staff operations. Ensures moderation notes meet academic quality
 * standards (5 to 500 characters), prevents authorization bypass (CWE-862, CWE-863),
 * and neutralizes null pointer dereference risks (CWE-476). </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Pranjal Singh
 * @version 1.00 2026-11-11 Initial release for TP3 Staff Role Prototype
 */
public class StaffValidator {

    /** Minimum allowable length for staff moderation and feedback notes. */
    public static final int MIN_NOTE_LENGTH = 5;

    /** Maximum allowable length for staff moderation and feedback notes. */
    public static final int MAX_NOTE_LENGTH = 500;

    /**
     * Validates whether a proposed staff moderation note satisfies length and content boundaries.
     * 
     * @param note proposed moderation or feedback note text
     * @return empty string if valid, or specific error message describing boundary failure
     */
    public static String validateModerationNote(String note) {
        // WHY: Check for null reference first to prevent unchecked NullPointerException crashes (CWE-476).
        if (note == null) {
            return "Validation Error: Moderation note cannot be null.";
        }

        // WHY: Trim leading and trailing whitespace to ensure contributors do not bypass minimum
        // length constraints using non-visible whitespace characters.
        String trimmed = note.trim();
        if (trimmed.isEmpty()) {
            return "Validation Error: Moderation note cannot be empty or blank.";
        }

        // WHY: Boundary Value Testing minimum constraint (5 characters). Ensures staff provide
        // meaningful actionable guidance rather than unhelpful abbreviations like 'bad'.
        if (trimmed.length() < MIN_NOTE_LENGTH) {
            return "Validation Error: Moderation note must be at least " + MIN_NOTE_LENGTH + " characters.";
        }

        // WHY: Boundary Value Testing maximum constraint (500 characters). Prevents UI layout
        // overflow in JavaFX dialogs and guards against denial-of-service memory exhaustion.
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            return "Validation Error: Moderation note cannot exceed " + MAX_NOTE_LENGTH + " characters.";
        }

        return ""; // Note satisfies all boundary requirements
    }

    /**
     * Verifies that the acting user holds authorized Staff or Administrator credentials.
     * 
     * @param actingUser currently authenticated user attempting the moderation operation
     * @return empty string if authorized, or descriptive security error message
     */
    public static String verifyStaffPermission(User actingUser) {
        // WHY: Guard against unauthenticated invocation where session context is missing or null.
        if (actingUser == null || actingUser.getUserName() == null || actingUser.getUserName().trim().isEmpty()) {
            return "Security Error: No authenticated user session found.";
        }

        // WHY: Administrators retain global governance privileges and can execute all staff actions.
        if (actingUser.getAdminRole()) {
            return "";
        }

        // WHY: In the Foundations role model, role1 is designated for the elevated Staff/Reviewer role.
        // Contributors and Viewers (role2) are strictly blocked from invoking staff moderation APIs (CWE-862).
        if (actingUser.getNewRole1()) {
            return "";
        }

        return "Unauthorized: User '" + actingUser.getUserName() 
                + "' lacks required Staff privileges to perform moderation or verification.";
    }

    /**
     * Validates that the requested review action type is supported by the system taxonomy.
     * 
     * @param reviewType action type string (e.g., FLAG, RESOLVE, VERIFY, ENDORSE)
     * @return empty string if valid, or descriptive error message
     */
    public static String validateReviewType(String reviewType) {
        if (reviewType == null || reviewType.trim().isEmpty()) {
            return "Validation Error: Review type cannot be empty.";
        }
        String upper = reviewType.trim().toUpperCase();
        if (upper.equals("FLAG") || upper.equals("RESOLVE") || upper.equals("VERIFY") || upper.equals("ENDORSE")) {
            return "";
        }
        return "Validation Error: Unsupported review action type: '" + reviewType + "'.";
    }

    /**
     * Verifies that the target lesson entity exists and has a positive identifier.
     * 
     * @param lesson target LessonLearned instance
     * @return empty string if valid, or descriptive error message
     */
    public static String validateTargetLesson(LessonLearned lesson) {
        if (lesson == null) {
            return "Error: Target lesson record does not exist.";
        }
        if (lesson.getId() <= 0) {
            return "Error: Invalid lesson ID: " + lesson.getId() + ". ID must be positive.";
        }
        return "";
    }
}
