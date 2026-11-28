package testing;

import java.util.Scanner;
import entityClasses.LessonLearned;
import entityClasses.LessonLearnedList;
import entityClasses.User;
import StaffModeration.StaffModerationManager;
import StaffModeration.StaffReviewRecord;
import StaffModeration.StaffValidator;

/*******
 * <p> Title: StaffModerationTestbed Class. </p>
 * 
 * <p> Description: Interactive console testbed for TP3 Staff operations. Enables manual
 * positive and negative testing of staff moderation flagging, resolution, feedback note
 * boundary validation, and technical verification stamps. Modeled after Dr. Carter's
 * PasswordEvaluationTestbed. </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Pranjal Singh
 * @version 1.00 2026-11-11 Initial release for TP3 Staff Manual Testbed
 */
public class StaffModerationTestbed {

    public static void main(String[] args) {
        System.out.println("==============================================================");
        System.out.println("  TP3 Staff Moderation & Verification Interactive Testbed      ");
        System.out.println("  Author: Sanidhya Tiwari | Team Project Phase 3              ");
        System.out.println("==============================================================");

        LessonLearnedList list = new LessonLearnedList();
        initializeSampleLessons(list);

        StaffModerationManager manager = new StaffModerationManager(list);

        // Define test users with distinct roles
        User adminUser = new User("AdminCarter", "pass1", "Lynn", "R", "Carter", "Lynn", "carter@asu.edu", true, false, false);
        User staffUser = new User("StaffSanidhya", "pass2", "Sanidhya", "", "Tiwari", "Sanidhya", "stiwari@asu.edu", false, true, false);
        User studentUser = new User("StudentAlice", "pass3", "Alice", "", "Wonder", "Alice", "alice@asu.edu", false, false, true);

        System.out.println("\n--- Initializing Test Baseline ---");
        System.out.println("Total Lessons: " + list.getTotalCount());
        System.out.println("Staff Reviewer: " + staffUser.getUserName());
        System.out.println("Administrator: " + adminUser.getUserName());
        System.out.println("Student Contributor: " + studentUser.getUserName());

        System.out.println("\n--- Executing Automated Scenario 1: Staff Flag Submission ---");
        executeManualFlagTest(manager, 101, staffUser, "Please revise: include explicit error handling for null input.");

        System.out.println("\n--- Executing Automated Scenario 2: Contributor Unauthorized Flag Attempt ---");
        executeManualFlagTest(manager, 102, studentUser, "Malicious student attempting to flag peer work.");

        System.out.println("\n--- Executing Automated Scenario 3: Technical Verification & Endorsement ---");
        executeManualVerifyTest(manager, 102, staffUser, "Verified: architectural patterns follow clean code guidelines.");

        System.out.println("\n--- Executing Automated Scenario 4: Resolving Active Moderation Flag ---");
        executeManualResolveTest(manager, 101, adminUser, "Author updated lesson description with defensive null checks.");

        System.out.println("\n==============================================================");
        System.out.println("  Interactive Testbed Demonstration Complete                   ");
        System.out.println("==============================================================");
    }

    private static void initializeSampleLessons(LessonLearnedList list) {
        list.addLesson(new LessonLearned(101, "JavaFX Canvas Rendering", "Use double buffering for smooth animations.", "Bob", "GUI", System.currentTimeMillis()));
        list.addLesson(new LessonLearned(102, "Database Indexing Best Practices", "Index columns frequently queried in WHERE clauses.", "Alice", "Database", System.currentTimeMillis()));
        list.addLesson(new LessonLearned(103, "Test Driven Development", "Write failing test first before implementing code.", "Charlie", "Testing", System.currentTimeMillis()));
    }

    public static void executeManualFlagTest(StaffModerationManager manager, int lessonId, User user, String note) {
        System.out.println("Attempting FLAG on Lesson #" + lessonId + " by User '" + user.getUserName() + "'...");
        String result = manager.submitModerationFlag(lessonId, user, note);
        if (result.isEmpty()) {
            System.out.println("  -> SUCCESS: Lesson #" + lessonId + " flagged with note: '" + note + "'");
        } else {
            System.out.println("  -> REJECTED AS EXPECTED: " + result);
        }
    }

    public static void executeManualVerifyTest(StaffModerationManager manager, int lessonId, User user, String note) {
        System.out.println("Attempting VERIFY on Lesson #" + lessonId + " by User '" + user.getUserName() + "'...");
        String result = manager.endorseAndVerifyLesson(lessonId, user, note);
        if (result.isEmpty()) {
            System.out.println("  -> SUCCESS: Lesson #" + lessonId + " verified with endorsement by '" + user.getUserName() + "'");
        } else {
            System.out.println("  -> REJECTED: " + result);
        }
    }

    public static void executeManualResolveTest(StaffModerationManager manager, int lessonId, User user, String note) {
        System.out.println("Attempting RESOLVE on Lesson #" + lessonId + " by User '" + user.getUserName() + "'...");
        String result = manager.resolveModerationFlag(lessonId, user, note);
        if (result.isEmpty()) {
            System.out.println("  -> SUCCESS: Lesson #" + lessonId + " flag resolved by '" + user.getUserName() + "'");
        } else {
            System.out.println("  -> REJECTED: " + result);
        }
    }
}
