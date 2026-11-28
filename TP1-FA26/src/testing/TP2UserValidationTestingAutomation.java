package testing;

import guiTools.LessonValidation;
import guiUserUpdate.UserValidation;

/*******
 * <p> Title: TP2UserValidationTestingAutomation Class. </p>
 * 
 * <p> Description: Boundary Value and Coverage Test Suite for TP2 critical utility classes:
 * guiUserUpdate.UserValidation and guiTools.LessonValidation. Evaluates input validation
 * constraints (CWE-20) and null pointer dereference guards (CWE-476).
 * Selected as classes in the TP2 solution that were authored by teammates (not by Sanidhya Tiwari). </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Pranjal Singh
 * @version 1.00 2026-11-11 Automated BVT & Coverage Suite for Task 2
 */
public class TP2UserValidationTestingAutomation {

    private static int testsPassed = 0;
    private static int testsFailed = 0;

    public static void main(String[] args) {
        System.out.println("======================================================================");
        System.out.println("  TP2 Boundary Value & Coverage Testing: UserValidation & LessonValidation");
        System.out.println("  Author: Sanidhya Tiwari | Task 2 Testing Automation                ");
        System.out.println("======================================================================");

        // --- Testing UserValidation.isValidName() ---
        System.out.println("\n--- Testing UserValidation.isValidName() Boundary Values ---");
        testName("TC-UV-01", "Null Name (CWE-476)", null, false);
        testName("TC-UV-02", "Empty String Length 0 (Min-1)", "", false);
        testName("TC-UV-03", "Single Character Length 1 (Min)", "A", true);
        testName("TC-UV-04", "Two Characters Length 2 (Min+1)", "Al", true);
        testName("TC-UV-05", "Nominal Name Length 15", "Alexander-Smith", true);
        testName("TC-UV-06", "Length 31 (Max-1)", "Abcdefghijklmnopqrstuvwxyzabcde", true);
        testName("TC-UV-07", "Length 32 (Max)", "Abcdefghijklmnopqrstuvwxyzabcdef", true);
        testName("TC-UV-08", "Length 33 (Max+1)", "Abcdefghijklmnopqrstuvwxyzabcdefg", false);
        testName("TC-UV-09", "Whitespace Only", "   ", false);
        testName("TC-UV-10", "Invalid Digits", "John2", false);
        testName("TC-UV-11", "Invalid Special Characters", "John_Doe@ASU", false);

        // --- Testing UserValidation.isValidEmail() ---
        System.out.println("\n--- Testing UserValidation.isValidEmail() Boundary Values ---");
        testEmail("TC-UE-01", "Null Email (CWE-476)", null, false);
        testEmail("TC-UE-02", "Length 5 (Min-1)", "a@b.c", false);
        testEmail("TC-UE-03", "Length 6 (Min)", "a@b.co", true);
        testEmail("TC-UE-04", "Length 7 (Min+1)", "ab@b.co", true);
        testEmail("TC-UE-05", "Nominal Valid Email", "student@asu.edu", true);
        testEmail("TC-UE-06", "Missing At Symbol", "studentasu.edu", false);
        testEmail("TC-UE-07", "Missing Domain TLD", "student@asu", false);
        testEmail("TC-UE-08", "Multiple Consecutive Dots", "stu..dent@asu.edu", false);
        testEmail("TC-UE-09", "Length 320 Valid Maximum Boundary", buildValidEmail(320), true);
        testEmail("TC-UE-10", "Length 321 Exceeding Maximum Boundary", buildValidEmail(321), false);

        // --- Testing LessonValidation.validate() ---
        System.out.println("\n--- Testing LessonValidation.validate() Boundary Values ---");
        testLesson("TC-LV-01", "All Valid Nominal Fields", "Valid Title", "Valid description meeting length requirements.", "Author1", "GUI", null);
        testLesson("TC-LV-02", "Null Title (CWE-476)", null, "Valid description.", "Author1", "GUI", "Title must be between 4 and 64");
        testLesson("TC-LV-03", "Title Length 3 (Min-1)", "Bug", "Valid description.", "Author1", "GUI", "Title must be between 4 and 64");
        testLesson("TC-LV-04", "Title Length 4 (Min)", "Test", "Valid description.", "Author1", "GUI", null);
        testLesson("TC-LV-05", "Title Length 64 (Max)", buildString(64), "Valid description.", "Author1", "GUI", null);
        testLesson("TC-LV-06", "Title Length 65 (Max+1)", buildString(65), "Valid description.", "Author1", "GUI", "Title must be between 4 and 64");
        testLesson("TC-LV-07", "Null Description (CWE-476)", "Valid Title", null, "Author1", "GUI", "Description must be between 10 and 1000");
        testLesson("TC-LV-08", "Description Length 9 (Min-1)", "Valid Title", "ShortDesc", "Author1", "GUI", "Description must be between 10 and 1000");
        testLesson("TC-LV-09", "Description Length 10 (Min)", "Valid Title", "1234567890", "Author1", "GUI", null);
        testLesson("TC-LV-10", "Description Length 1000 (Max)", "Valid Title", buildString(1000), "Author1", "GUI", null);
        testLesson("TC-LV-11", "Description Length 1001 (Max+1)", "Valid Title", buildString(1001), "Author1", "GUI", "Description must be between 10 and 1000");
        testLesson("TC-LV-12", "Null Author", "Valid Title", "Valid description.", null, "GUI", "Author cannot be empty");
        testLesson("TC-LV-13", "Empty Author", "Valid Title", "Valid description.", "   ", "GUI", "Author cannot be empty");
        testLesson("TC-LV-14", "Null Category", "Valid Title", "Valid description.", "Author1", null, "Category cannot be empty");
        testLesson("TC-LV-15", "Empty Category", "Valid Title", "Valid description.", "Author1", "   ", "Category cannot be empty");

        System.out.println("\n======================================================================");
        System.out.println("  TP2 TEST SUMMARY: " + testsPassed + " PASSED, " + testsFailed + " FAILED (Total: " + (testsPassed + testsFailed) + ")");
        System.out.println("======================================================================");
    }

    private static void testName(String id, String label, String input, boolean expected) {
        boolean actual = UserValidation.isValidName(input);
        if (actual == expected) {
            testsPassed++;
            System.out.println("[PASS] " + id + ": " + label + " | Input: '" + input + "' -> Expected: " + expected + ", Actual: " + actual);
        } else {
            testsFailed++;
            System.out.println("[FAIL] " + id + ": " + label + " | Input: '" + input + "' -> Expected: " + expected + ", Actual: " + actual);
        }
    }

    private static void testEmail(String id, String label, String input, boolean expected) {
        boolean actual = UserValidation.isValidEmail(input);
        if (actual == expected) {
            testsPassed++;
            System.out.println("[PASS] " + id + ": " + label + " | Expected: " + expected + ", Actual: " + actual);
        } else {
            testsFailed++;
            System.out.println("[FAIL] " + id + ": " + label + " | Expected: " + expected + ", Actual: " + actual);
        }
    }

    private static void testLesson(String id, String label, String title, String desc, String author, String cat, String expectedErrorSubstr) {
        String result = LessonValidation.validate(title, desc, author, cat);
        boolean pass;
        if (expectedErrorSubstr == null) {
            pass = (result == null);
        } else {
            pass = (result != null && result.contains(expectedErrorSubstr));
        }
        if (pass) {
            testsPassed++;
            System.out.println("[PASS] " + id + ": " + label + " -> " + (result == null ? "VALID" : "Error: " + result));
        } else {
            testsFailed++;
            System.out.println("[FAIL] " + id + ": " + label + " -> Got: " + result);
        }
    }

    private static String buildString(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append('A');
        }
        return sb.toString();
    }

    private static String buildValidEmail(int totalLen) {
        String suffix = "@asu.edu";
        int prefixLen = totalLen - suffix.length();
        if (prefixLen <= 0) return "a@b.co";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < prefixLen; i++) {
            sb.append('a');
        }
        sb.append(suffix);
        return sb.toString();
    }
}
