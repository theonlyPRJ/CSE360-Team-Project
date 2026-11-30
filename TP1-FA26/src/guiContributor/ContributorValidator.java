package guiContributor;

import entityClasses.LessonLearned;
import entityClasses.User;

/*******
 * <p> Title: ContributorValidator Class. </p>
 * 
 * <p> Description: Provides static input validation, role ownership verification, and
 * Epic 5 lock-enforcement methods for Contributor Lesson Learned operations in Phase Two
 * and Phase Three. Evaluates syntactic boundaries for title, description, category, author,
 * and search query inputs, and enforces ownership and curator lock guards before update or
 * delete operations execute. </p>
 * 
 * <p> Tested By: {@code testing.Epic5LockingJUnitTest},
 * {@code testing.ContributorTestingAutomation}, and Manual Tests MT-01 through MT-04. </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 * 
 * @author Sanidhya Tiwari
 * @version 3.00 2026-11-29 Added Epic 5 field-level and full-lesson lock guards.
 */
public class ContributorValidator {

    /** Approved course categories for classifying lessons learned. */
    public static final String[] APPROVED_CATEGORIES = {
        "GUI",
        "Architecture",
        "Database",
        "Testing",
        "Version Control",
        "General"
    };

    /**
     * Default constructor.
     */
    public ContributorValidator() {
    }

    /*****
     * <p> Method: validateTitle(String title) </p>
     * 
     * <p> Description: Validates that a lesson title is non-null, not blank, and between
     * 4 and 64 characters in length after trimming whitespace (TP2-REQ-02, US-HW2-01). </p>
     * 
     * @param title candidate title string provided by the contributor
     * @return empty string if valid, or a descriptive error message if invalid
     */
    public static String validateTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            return "Error: Title cannot be blank. Please provide a concise summary title (4 to 64 characters).";
        }
        int length = title.trim().length();
        if (length < 4) {
            return "Error: Title is too short (" + length + " chars). Title must be between 4 and 64 characters.";
        }
        if (length > 64) {
            return "Error: Title is too long (" + length + " chars). Title must be between 4 and 64 characters.";
        }
        return "";
    }

    /*****
     * <p> Method: validateDescription(String description) </p>
     * 
     * <p> Description: Validates that a lesson description body is non-null, not blank, and between
     * 10 and 1000 characters in length after trimming whitespace (TP2-REQ-03, US-HW2-01). </p>
     * 
     * @param description candidate description body text
     * @return empty string if valid, or a descriptive error message if invalid
     */
    public static String validateDescription(String description) {
        if (description == null || description.trim().isEmpty()) {
            return "Error: Description cannot be empty. Please explain the technical issue and resolution (10 to 1000 characters).";
        }
        int length = description.trim().length();
        if (length < 10) {
            return "Error: Description is too short (" + length + " chars). Description must be between 10 and 1000 characters.";
        }
        if (length > 1000) {
            return "Error: Description is too long (" + length + " chars). Description must be between 10 and 1000 characters.";
        }
        return "";
    }

    /*****
     * <p> Method: validateCategory(String category) </p>
     * 
     * <p> Description: Validates that the selected category is non-null, non-blank, not left on
     * the default placeholder, and matches one of the approved technical categories (TP2-REQ-04). </p>
     * 
     * @param category candidate category string
     * @return empty string if valid, or a descriptive error message if invalid
     */
    public static String validateCategory(String category) {
        if (category == null || category.trim().isEmpty() || "Select Category".equalsIgnoreCase(category.trim())) {
            return "Error: Category is required. Please select an approved technical category.";
        }
        String trimmed = category.trim();
        for (String approved : APPROVED_CATEGORIES) {
            if (approved.equalsIgnoreCase(trimmed)) {
                return "";
            }
        }
        return "Error: Invalid category '" + trimmed + "'. Allowed categories: GUI, Architecture, Database, Testing, Version Control, General.";
    }

    /*****
     * <p> Method: validateAuthor(String author) </p>
     * 
     * <p> Description: Validates that the author username is non-null, non-blank, starts with
     * a letter, and contains between 4 and 32 alphanumeric characters (TP2-REQ-04). </p>
     * 
     * @param author candidate contributor username
     * @return empty string if valid, or a descriptive error message if invalid
     */
    public static String validateAuthor(String author) {
        if (author == null || author.trim().isEmpty()) {
            return "Error: Author username is required and cannot be blank.";
        }
        String trimmed = author.trim();
        if (trimmed.length() < 4 || trimmed.length() > 32) {
            return "Error: Author username must be between 4 and 32 characters.";
        }
        if (!Character.isLetter(trimmed.charAt(0))) {
            return "Error: Author username must start with an alphabetic character.";
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (!Character.isLetterOrDigit(c)) {
                return "Error: Author username must contain only alphanumeric characters.";
            }
        }
        return "";
    }

    /*****
     * <p> Method: validateSearchKeyword(String keyword) </p>
     * 
     * <p> Description: Validates search query strings to ensure they do not exceed the maximum
     * allowed length of 64 characters (TP2-REQ-06, US-HW2-02). Blank keywords are permitted and
     * return the full collection. </p>
     * 
     * @param keyword candidate search query string
     * @return empty string if valid, or a descriptive error message if invalid
     */
    public static String validateSearchKeyword(String keyword) {
        if (keyword != null && keyword.trim().length() > 64) {
            return "Error: Search keyword exceeds the maximum length of 64 characters.";
        }
        return "";
    }

    /*****
     * <p> Method: validateLessonFields(String title, String description, String author, String category) </p>
     * 
     * <p> Description: Evaluates all fields required to create or update a LessonLearned entity
     * in sequential priority order (TP2-REQ-01 through TP2-REQ-04). </p>
     * 
     * @param title candidate title
     * @param description candidate description
     * @param author candidate author username
     * @param category candidate category
     * @return empty string if all fields are valid, or the first encountered error message
     */
    public static String validateLessonFields(String title, String description, String author, String category) {
        String err = validateTitle(title);
        if (!err.isEmpty()) return err;

        err = validateDescription(description);
        if (!err.isEmpty()) return err;

        err = validateAuthor(author);
        if (!err.isEmpty()) return err;

        err = validateCategory(category);
        if (!err.isEmpty()) return err;

        return "";
    }

    /*****
     * <p> Method: verifyModifyPermission(LessonLearned lesson, User actingUser) </p>
     * 
     * <p> Description: Verifies whether the active logged-in User has permission to update or
     * delete the specified LessonLearned record (TP2-REQ-09, TP2-REQ-11, US-HW2-03, US-HW2-04).
     * Modification is permitted only if the acting user is the original author or holds the
     * Administrator role. </p>
     * 
     * @param lesson target LessonLearned record to modify or delete
     * @param actingUser currently authenticated User attempting the operation
     * @return empty string if authorized, or a descriptive authorization error message
     */
    public static String verifyModifyPermission(LessonLearned lesson, User actingUser) {
        if (lesson == null) {
            return "Error: Target lesson record does not exist.";
        }
        if (actingUser == null || actingUser.getUserName() == null || actingUser.getUserName().trim().isEmpty()) {
            return "Error: No authenticated user session found.";
        }
        // Administrators have global governance privileges to edit or remove any lesson
        if (actingUser.getAdminRole()) {
            return "";
        }
        if (lesson.getAuthor() != null && lesson.getAuthor().equalsIgnoreCase(actingUser.getUserName().trim())) {
            return "";
        }
        return "Unauthorized: User '" + actingUser.getUserName()
                + "' cannot modify or delete a lesson authored by '" + lesson.getAuthor() + "'.";
    }

    /*****
     * <p> Method: verifyUpdateAllowed(LessonLearned lesson, String newTitle, String newDescription, String newCategory) </p>
     * 
     * <p> Description: Verifies whether a lesson update is allowed under Epic 5 full-lesson and
     * field-level lock rules (US-S5.1, US-S5.2). Unlocked fields may still be updated when other
     * fields on the same lesson are locked, provided the locked fields are unchanged. </p>
     * 
     * @param lesson existing LessonLearned record before update
     * @param newTitle proposed new title
     * @param newDescription proposed new description
     * @param newCategory proposed new category
     * @return empty string if update is allowed, or a descriptive lock rejection message
     */
    public static String verifyUpdateAllowed(LessonLearned lesson, String newTitle, String newDescription, String newCategory) {
        if (lesson == null) {
            return "Error: Target lesson record does not exist.";
        }
        String reasonSuffix = (lesson.getLockReason() != null && !lesson.getLockReason().isEmpty())
                ? " Reason: " + lesson.getLockReason()
                : "";

        // Check full-lesson lock before field-level checks so contributors get an immediate full-lock message
        if (lesson.isLocked()) {
            return "Locked: This entire lesson is locked by a curator and cannot be modified." + reasonSuffix;
        }

        String trimmedTitle = (newTitle != null) ? newTitle.trim() : "";
        String trimmedDesc = (newDescription != null) ? newDescription.trim() : "";
        String trimmedCat = (newCategory != null) ? newCategory.trim() : "";

        if (lesson.isTitleLocked() && !trimmedTitle.equals(lesson.getTitle())) {
            return "Locked: The Title field is locked by a curator and cannot be altered." + reasonSuffix;
        }
        if (lesson.isDescriptionLocked() && !trimmedDesc.equals(lesson.getDescription())) {
            return "Locked: The Description field is locked by a curator and cannot be altered." + reasonSuffix;
        }
        if (lesson.isCategoryLocked() && !trimmedCat.equals(lesson.getCategory())) {
            return "Locked: The Category field is locked by a curator and cannot be altered." + reasonSuffix;
        }
        return "";
    }

    /*****
     * <p> Method: verifyExperienceUpdateAllowed(LessonLearned lesson) </p>
     * 
     * <p> Description: Verifies whether experience and effort fields may be updated on the target
     * lesson under Epic 5 lock rules (US-S5.1, US-S5.2). </p>
     * 
     * @param lesson target LessonLearned record
     * @return empty string if allowed, or a descriptive lock rejection message
     */
    public static String verifyExperienceUpdateAllowed(LessonLearned lesson) {
        if (lesson == null) {
            return "Error: Target lesson record does not exist.";
        }
        String reasonSuffix = (lesson.getLockReason() != null && !lesson.getLockReason().isEmpty())
                ? " Reason: " + lesson.getLockReason()
                : "";
        if (lesson.isLocked() || lesson.isExperienceLocked()) {
            return "Locked: Experience and effort fields are locked by a curator and cannot be modified." + reasonSuffix;
        }
        return "";
    }

    /*****
     * <p> Method: verifyDeleteAllowed(LessonLearned lesson, User actingUser) </p>
     * 
     * <p> Description: Verifies whether the acting user may delete the target lesson, enforcing
     * both ownership authorization and Epic 5 delete prevention (US-S5.2: a lesson cannot be
     * deleted if the lesson or any individual field is locked). </p>
     * 
     * @param lesson target LessonLearned record
     * @param actingUser currently authenticated User attempting deletion
     * @return empty string if deletion is allowed, or a descriptive rejection message
     */
    public static String verifyDeleteAllowed(LessonLearned lesson, User actingUser) {
        String permError = verifyModifyPermission(lesson, actingUser);
        if (!permError.isEmpty()) {
            return permError;
        }
        // Enforce US-S5.2 even if an individual field rather than the whole lesson is locked
        if (lesson.hasAnyLockedField()) {
            String reasonSuffix = (lesson.getLockReason() != null && !lesson.getLockReason().isEmpty())
                    ? " Reason: " + lesson.getLockReason()
                    : "";
            return "Locked: This lesson or one or more of its fields is locked and cannot be deleted." + reasonSuffix;
        }
        return "";
    }
}
