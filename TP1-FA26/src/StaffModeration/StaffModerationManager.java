package StaffModeration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import entityClasses.LessonLearned;
import entityClasses.LessonLearnedList;
import entityClasses.User;

/*******
 * <p> Title: StaffModerationManager Class. </p>
 * 
 * <p> Description: Central controller and service manager for TP3 Staff operations.
 * Implements the Staff Concept of Operations (ConOps) workflows, coordinating moderation
 * flagging, structured resolution feedback, SME technical verification certification,
 * and immutable review audit logging. Synchronized methods prevent race conditions (CWE-362). </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Pranjal Singh
 * @version 1.00 2026-11-11 Initial release for TP3 Staff Role Prototype
 */
public class StaffModerationManager {

    // Thread-safe reference to the shared LessonLearned collection
    private final LessonLearnedList lessonList;

    // In-memory persistent audit log of all completed staff review transactions
    private final List<StaffReviewRecord> reviewHistory;

    // Monotonically increasing identifier sequence for staff review records
    private int nextReviewId;

    /**
     * Initializes the StaffModerationManager with the shared LessonLearnedList.
     * 
     * @param lessonList shared lesson collection manager
     */
    public StaffModerationManager(LessonLearnedList lessonList) {
        // WHY: Defend against null collection reference injection during manager instantiation.
        if (lessonList == null) {
            throw new IllegalArgumentException("StaffModerationManager requires a non-null LessonLearnedList.");
        }
        this.lessonList = lessonList;
        this.reviewHistory = new ArrayList<>();
        this.nextReviewId = 1001;
    }

    /**
     * Submits an administrative or peer-review moderation flag against a specific lesson.
     * 
     * @param lessonId unique identifier of the lesson to flag
     * @param staffUser authenticated user submitting the moderation review
     * @param moderationNote actionable guidance or reason for flag (5-500 chars)
     * @return empty string if flag was successfully recorded, or error message describing failure
     */
    public synchronized String submitModerationFlag(int lessonId, User staffUser, String moderationNote) {
        // WHY: Role-based authorization guard ensures only Staff or Administrators can flag lessons.
        String authError = StaffValidator.verifyStaffPermission(staffUser);
        if (!authError.isEmpty()) {
            return authError;
        }

        // WHY: Enforce boundary validation on moderation feedback note before updating lesson state.
        String noteError = StaffValidator.validateModerationNote(moderationNote);
        if (!noteError.isEmpty()) {
            return noteError;
        }

        // WHY: Locate lesson in master collection; reject non-existent IDs to avoid dangling audits.
        Optional<LessonLearned> optLesson = lessonList.findById(lessonId);
        if (!optLesson.isPresent()) {
            return "Error: Lesson with ID #" + lessonId + " does not exist.";
        }

        LessonLearned lesson = optLesson.get();

        // WHY: Atomic state update: mark lesson as flagged and update moderation note.
        lesson.setFlagged(true);
        lesson.setModerationNote(moderationNote.trim());

        // WHY: Record immutable transaction in audit history for compliance and accountability.
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        StaffReviewRecord record = new StaffReviewRecord(
                nextReviewId++,
                lessonId,
                staffUser.getUserName(),
                "FLAG",
                moderationNote.trim(),
                timestamp,
                lesson.isVerified(),
                lesson.getEndorsementCount()
        );
        reviewHistory.add(record);

        return ""; // Flag successfully applied
    }

    /**
     * Resolves an existing moderation flag on a lesson, reinstating it to good standing.
     * 
     * @param lessonId unique identifier of the lesson to resolve
     * @param staffUser authenticated staff member resolving the flag
     * @param resolutionNote explanation of how the issue was remediated (5-500 chars)
     * @return empty string if resolved, or error message describing failure
     */
    public synchronized String resolveModerationFlag(int lessonId, User staffUser, String resolutionNote) {
        // WHY: Authorization guard enforces that resolution requires elevated staff credentials.
        String authError = StaffValidator.verifyStaffPermission(staffUser);
        if (!authError.isEmpty()) {
            return authError;
        }

        // WHY: Resolution notes must be documented to explain why the flag was lifted.
        String noteError = StaffValidator.validateModerationNote(resolutionNote);
        if (!noteError.isEmpty()) {
            return noteError;
        }

        Optional<LessonLearned> optLesson = lessonList.findById(lessonId);
        if (!optLesson.isPresent()) {
            return "Error: Lesson with ID #" + lessonId + " does not exist.";
        }

        LessonLearned lesson = optLesson.get();

        // WHY: Defend against no-op resolution calls when the lesson is not actually flagged.
        if (!lesson.isFlagged()) {
            return "Error: Lesson #" + lessonId + " is not currently in a flagged state.";
        }

        // WHY: Clear flag status and update moderation note with resolution confirmation.
        lesson.setFlagged(false);
        lesson.setModerationNote("RESOLVED: " + resolutionNote.trim());

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        StaffReviewRecord record = new StaffReviewRecord(
                nextReviewId++,
                lessonId,
                staffUser.getUserName(),
                "RESOLVE",
                resolutionNote.trim(),
                timestamp,
                lesson.isVerified(),
                lesson.getEndorsementCount()
        );
        reviewHistory.add(record);

        return ""; // Resolved successfully
    }

    /**
     * Applies official Subject Matter Expert (SME) technical verification and increments endorsements.
     * 
     * @param lessonId target lesson ID to verify
     * @param staffUser authenticated staff member certifying the lesson
     * @param endorsementNote review comment regarding technical merit (5-500 chars)
     * @return empty string if successfully verified, or error message describing failure
     */
    public synchronized String endorseAndVerifyLesson(int lessonId, User staffUser, String endorsementNote) {
        String authError = StaffValidator.verifyStaffPermission(staffUser);
        if (!authError.isEmpty()) {
            return authError;
        }

        String noteError = StaffValidator.validateModerationNote(endorsementNote);
        if (!noteError.isEmpty()) {
            return noteError;
        }

        Optional<LessonLearned> optLesson = lessonList.findById(lessonId);
        if (!optLesson.isPresent()) {
            return "Error: Lesson with ID #" + lessonId + " does not exist.";
        }

        LessonLearned lesson = optLesson.get();

        // WHY: Flagged lessons cannot be certified until all moderation issues are cleared first.
        if (lesson.isFlagged()) {
            return "Error: Cannot verify Lesson #" + lessonId + " while active moderation flags remain unresolved.";
        }

        // WHY: Set technical verification certification and increment peer endorsement counter.
        lesson.setVerified(true);
        lesson.setEndorsementCount(lesson.getEndorsementCount() + 1);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        StaffReviewRecord record = new StaffReviewRecord(
                nextReviewId++,
                lessonId,
                staffUser.getUserName(),
                "VERIFY",
                endorsementNote.trim(),
                timestamp,
                true,
                lesson.getEndorsementCount()
        );
        reviewHistory.add(record);

        return ""; // Verification successfully applied
    }

    /**
     * Retrieves an unmodifiable view of all pending flagged lessons awaiting staff triage.
     * 
     * @return List of flagged LessonLearned records
     */
    public synchronized List<LessonLearned> getAllPendingFlaggedLessons() {
        List<LessonLearned> flaggedSubset = new ArrayList<>();
        for (LessonLearned lesson : lessonList.getAllLessons()) {
            if (lesson.isFlagged()) {
                flaggedSubset.add(lesson);
            }
        }
        return Collections.unmodifiableList(flaggedSubset);
    }

    /**
     * Retrieves an unmodifiable view of all officially verified lessons.
     * 
     * @return List of verified LessonLearned records
     */
    public synchronized List<LessonLearned> getAllVerifiedLessons() {
        List<LessonLearned> verifiedSubset = new ArrayList<>();
        for (LessonLearned lesson : lessonList.getAllLessons()) {
            if (lesson.isVerified()) {
                verifiedSubset.add(lesson);
            }
        }
        return Collections.unmodifiableList(verifiedSubset);
    }

    /**
     * Retrieves the complete chronological audit trail of reviews for a specific lesson.
     * 
     * @param lessonId target lesson identifier
     * @return List of StaffReviewRecord instances
     */
    public synchronized List<StaffReviewRecord> getReviewHistoryForLesson(int lessonId) {
        List<StaffReviewRecord> history = new ArrayList<>();
        for (StaffReviewRecord record : reviewHistory) {
            if (record.getLessonId() == lessonId) {
                history.add(record);
            }
        }
        return Collections.unmodifiableList(history);
    }

    /**
     * Retrieves the entire system-wide audit history.
     * 
     * @return unmodifiable list of all review records
     */
    public synchronized List<StaffReviewRecord> getAllReviewHistory() {
        return Collections.unmodifiableList(reviewHistory);
    }
}
