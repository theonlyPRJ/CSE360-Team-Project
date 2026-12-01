package testing;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import entityClasses.LessonLearned;
import entityClasses.LessonLearnedList;
import entityClasses.User;
import guiContributor.ContributorValidator;

/*******
 * <p> Title: Epic5LockingJUnitTest Class. </p>
 * 
 * <p> Description: JUnit 5 test suite validating TP3 Epic 5 (US-S5.1 and US-S5.2)
 * field-level locking, full-lesson locking, lock reason metadata, and delete prevention
 * across {@link LessonLearned}, {@link LessonLearnedList}, and
 * {@link ContributorValidator}. </p>
 * 
 * <p> Tested Interfaces and Data Flow: </p>
 * <ul>
 *   <li><b>Data Used:</b> {@link LessonLearned} entities, {@link LessonLearnedList}
 *       collection fixtures, curator and contributor {@link User} accounts, and field lock
 *       identifiers ("title", "description", "category", "experience").</li>
 *   <li><b>Data Produced:</b> Boolean mutation outcomes, lock state flags, delete eligibility
 *       indicators, and diagnostic validation error strings.</li>
 * </ul>
 * 
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 * 
 * @author Sanidhya Tiwari
 * @version 1.00 2026-11-29 Initial JUnit 5 test suite for TP3 Epic 5 Locking.
 */
public class Epic5LockingJUnitTest {

    /** Shared list fixture re-initialized before each test case for test isolation. */
    private LessonLearnedList lessonList;

    /** Standard contributor account used for ownership and lock checks. */
    private User contributorUser;

    /**
     * Default constructor required by JUnit 5 test discovery.
     */
    public Epic5LockingJUnitTest() {
    }

    /**
     * Initializes a clean {@link LessonLearnedList} with one unlocked baseline record
     * before each JUnit test method executes.
     */
    @BeforeEach
    public void setUp() {
        lessonList = new LessonLearnedList();
        contributorUser = new User(
                "Sanidhya", "ValidPass1!", "Sanidhya", "", "Tiwari",
                "Sanidhya", "stiwar60@asu.edu", false, true, false
        );

        LessonLearned baseline = new LessonLearned(
                501,
                "H2 Connection Pool Cleanup",
                "Close active H2 connections during application shutdown to avoid lock errors.",
                "Sanidhya",
                "Database",
                1732900000000L
        );
        baseline.setExperienceDetails("Tested shutdown hook across three restarts.");
        baseline.setTimeSpentMinutes(45);
        baseline.setTeamEffort("1 developer, 45 mins");
        lessonList.addLesson(baseline);
    }

    /**
     * Verifies US-S5.1 and US-S5.2: Applying a full-lesson lock blocks core updates,
     * blocks experience updates, and prevents deletion while preserving lock metadata.
     */
    @Test
    @DisplayName("US-S5.1 / US-S5.2: Full-lesson lock blocks all updates and prevents delete")
    public void testFullLessonLockBlocksAllUpdatesAndDeletes() {
        boolean lockApplied = lessonList.setFullLessonLock(501, true, "Graded for TP3", "CuratorGauri");
        assertTrue(lockApplied, "Full lock should succeed for existing lesson ID 501");

        LessonLearned target = lessonList.findById(501).orElseThrow();
        assertTrue(target.isLocked());
        assertTrue(target.hasAnyLockedField());
        assertFalse(target.canDelete(), "Locked lesson must not be deletable");
        assertEquals("Graded for TP3", target.getLockReason());
        assertEquals("CuratorGauri", target.getLockedBy());

        // Validator must reject both core updates and deletion with a Locked message
        String updateMsg = ContributorValidator.verifyUpdateAllowed(
                target, "New Title", "Updated description that is long enough.", "GUI");
        assertTrue(updateMsg.startsWith("Locked:"));
        assertTrue(updateMsg.contains("Graded for TP3"));

        String deleteMsg = ContributorValidator.verifyDeleteAllowed(target, contributorUser);
        assertTrue(deleteMsg.startsWith("Locked:"));

        // Collection mutators must reject the update, experience edit, and delete
        assertFalse(lessonList.updateLesson(501, "New Title", "Updated description that is long enough.", "GUI"));
        assertFalse(lessonList.updateExperienceInfo(501, "Extra notes", 60, "2 devs"));
        assertFalse(lessonList.deleteLesson(501));
        assertTrue(lessonList.findById(501).isPresent(), "Locked lesson must remain in collection");
    }

    /**
     * Verifies US-S5.1 and US-S5.2: Locking only the Description field blocks changes to
     * Description and blocks deletion, while still allowing edits to unlocked fields
     * (Title and Category).
     */
    @Test
    @DisplayName("US-S5.1 / US-S5.2: Field-level lock allows unlocked field edits but blocks delete")
    public void testDescriptionFieldLockAllowsUnlockedEditsButBlocksDelete() {
        boolean fieldLocked = lessonList.setFieldLock(501, "description", true, "Verified technical steps", "CuratorGauri");
        assertTrue(fieldLocked);

        LessonLearned target = lessonList.findById(501).orElseThrow();
        assertFalse(target.isLocked());
        assertTrue(target.isDescriptionLocked());
        assertFalse(target.isTitleLocked());
        assertTrue(target.hasAnyLockedField());
        assertFalse(target.canDelete(), "Any locked field must disable deletion per US-S5.2");

        // Changing description must be rejected
        String blockedDescMsg = ContributorValidator.verifyUpdateAllowed(
                target, target.getTitle(), "Attempting to overwrite locked description.", target.getCategory());
        assertTrue(blockedDescMsg.startsWith("Locked:"));
        assertFalse(lessonList.updateLesson(501, target.getTitle(), "Attempting to overwrite locked description.", target.getCategory()));

        // Keeping description unchanged while updating unlocked title and category must succeed
        String allowedMsg = ContributorValidator.verifyUpdateAllowed(
                target, "H2 Shutdown Hook Fix", target.getDescription(), "Architecture");
        assertEquals("", allowedMsg);
        assertTrue(lessonList.updateLesson(501, "H2 Shutdown Hook Fix", target.getDescription(), "Architecture"));
        assertEquals("H2 Shutdown Hook Fix", lessonList.findById(501).orElseThrow().getTitle());

        // Deletion must still be blocked because description remains locked
        assertFalse(lessonList.deleteLesson(501));
    }

    /**
     * Verifies US-S5.1: Individual Title and Category locks independently block edits to
     * their respective fields while leaving other unlocked fields editable.
     */
    @Test
    @DisplayName("US-S5.1: Title and Category field locks block targeted fields independently")
    public void testTitleAndCategoryFieldLocks() {
        assertTrue(lessonList.setFieldLock(501, "title", true, "Standardized title", "CuratorGauri"));
        assertTrue(lessonList.setFieldLock(501, "category", true, "Standardized category", "CuratorGauri"));

        LessonLearned target = lessonList.findById(501).orElseThrow();
        assertTrue(target.isFieldLocked("title"));
        assertTrue(target.isFieldLocked("category"));
        assertFalse(target.isFieldLocked("description"));

        // Modifying locked title must fail
        assertFalse(lessonList.updateLesson(501, "Modified Title", target.getDescription(), target.getCategory()));

        // Modifying locked category must fail
        assertFalse(lessonList.updateLesson(501, target.getTitle(), target.getDescription(), "Testing"));

        // Modifying only the unlocked description must succeed
        String newDesc = "Updated description explaining H2 shutdown cleanup in detail.";
        assertTrue(lessonList.updateLesson(501, target.getTitle(), newDesc, target.getCategory()));
        assertEquals(newDesc, lessonList.findById(501).orElseThrow().getDescription());
    }

    /**
     * Verifies US-S5.1 and US-S5.2: Locking the Experience/Effort fields blocks
     * experience updates and deletion while allowing core text updates when unlocked.
     */
    @Test
    @DisplayName("US-S5.1 / US-S5.2: Experience field lock blocks effort edits and deletion")
    public void testExperienceFieldLockBlocksEffortUpdates() {
        assertTrue(lessonList.setFieldLock(501, "experience", true, "Effort audited", "CuratorGauri"));

        LessonLearned target = lessonList.findById(501).orElseThrow();
        assertTrue(target.isExperienceLocked());
        assertFalse(target.canDelete());

        String expErr = ContributorValidator.verifyExperienceUpdateAllowed(target);
        assertTrue(expErr.startsWith("Locked:"));
        assertFalse(lessonList.updateExperienceInfo(501, "Tampered effort", 999, "10 devs"));
        assertEquals(45, lessonList.findById(501).orElseThrow().getTimeSpentMinutes());
        assertFalse(lessonList.deleteLesson(501));
    }

    /**
     * Verifies US-S5.1 and US-S5.2: Unlocking a lesson clears lock metadata when no
     * locks remain and restores contributor edit and delete capabilities.
     */
    @Test
    @DisplayName("US-S5.1 / US-S5.2: Unlocking restores edit and delete permissions")
    public void testUnlockRestoresEditAndDeleteCapability() {
        lessonList.setFullLessonLock(501, true, "Temporary hold", "CuratorGauri");
        assertFalse(lessonList.canDeleteLesson(501));

        // Unlock full lesson
        assertTrue(lessonList.setFullLessonLock(501, false, "", "CuratorGauri"));
        LessonLearned target = lessonList.findById(501).orElseThrow();

        assertFalse(target.hasAnyLockedField());
        assertTrue(target.canDelete());
        assertEquals("", target.getLockReason(), "Lock reason should clear once all locks are removed");
        assertEquals("", ContributorValidator.verifyDeleteAllowed(target, contributorUser));

        assertTrue(lessonList.deleteLesson(501));
        assertTrue(lessonList.findById(501).isEmpty());
    }

    /**
     * Verifies negative edge cases: invalid field names and non-existent lesson IDs are
     * rejected cleanly without throwing exceptions or altering existing records.
     */
    @Test
    @DisplayName("Negative Test: Reject invalid field names and non-existent lesson IDs")
    public void testInvalidFieldNameAndMissingIdRejected() {
        assertFalse(lessonList.setFieldLock(501, "nonExistentField", true, "Test", "CuratorGauri"));
        assertFalse(lessonList.setFieldLock(9999, "title", true, "Test", "CuratorGauri"));
        assertFalse(lessonList.setFullLessonLock(9999, true, "Test", "CuratorGauri"));
        assertFalse(lessonList.canDeleteLesson(9999));

        // Ensure baseline record remained unlocked after rejected lock calls
        assertTrue(lessonList.findById(501).orElseThrow().canDelete());
    }
}
