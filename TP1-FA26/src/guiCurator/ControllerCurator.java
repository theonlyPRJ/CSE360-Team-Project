package guiCurator;

import database.Database;
import entityClasses.LessonLearned;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

/*******
 * <p> Title: ControllerCurator Class. </p>
 * 
 * <p> Description: Controller handling curator workflow actions including AI tag generation, 
 * AI lesson refinement, locking, and navigation. </p>
 * 
 * @author Junbo You
 */
public class ControllerCurator {

    private static Database theDatabase = applicationMain.FoundationsMain.database;

    public ControllerCurator() {
    }

    protected static void performGenerateAiTags() {
        LessonLearned selected = ViewCuratorHome.table_Lessons.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ViewCuratorHome.label_Status.setText("Please select a lesson from the table first.");
            ViewCuratorHome.label_Status.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            return;
        }

        String aiTags = ModelCurator.generateAiTags(selected.getTitle(), selected.getDescription(), selected.getCategory());
        ViewCuratorHome.text_SearchTags.setText(aiTags);
        ViewCuratorHome.label_Status.setText("AI generated search tags successfully.");
        ViewCuratorHome.label_Status.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
    }

    protected static void performSaveTags() {
        LessonLearned selected = ViewCuratorHome.table_Lessons.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ViewCuratorHome.label_Status.setText("Please select a lesson to save tags.");
            ViewCuratorHome.label_Status.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            return;
        }

        try {
            String tags = ViewCuratorHome.text_SearchTags.getText();
            boolean success = theDatabase.updateLessonCuratorAIFields(selected.getId(), tags, selected.getRefinedContent());
            if (success) {
                ViewCuratorHome.label_Status.setText("Search tags saved successfully!");
                ViewCuratorHome.label_Status.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                showAlert(Alert.AlertType.INFORMATION, "Success", "Approved search tags saved.");
                ViewCuratorHome.loadAllLessonsIntoTable();
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    protected static void performSuggestAiRefinement() {
        String original = ViewCuratorHome.text_OriginalText.getText();
        if (original == null || original.isEmpty()) {
            ViewCuratorHome.label_Status.setText("No original text to refine.");
            return;
        }

        String aiRefined = ModelCurator.generateAiRefinement(original);
        ViewCuratorHome.text_RefinedText.setText(aiRefined);
        ViewCuratorHome.label_Status.setText("AI refinement suggestion generated.");
        ViewCuratorHome.label_Status.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
    }

    protected static void performSaveRefinement() {
        LessonLearned selected = ViewCuratorHome.table_Lessons.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ViewCuratorHome.label_Status.setText("Please select a lesson to save refinement.");
            ViewCuratorHome.label_Status.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            return;
        }

        try {
            String refined = ViewCuratorHome.text_RefinedText.getText();
            boolean success = theDatabase.updateLessonCuratorAIFields(selected.getId(), selected.getSearchTags(), refined);
            if (success) {
                ViewCuratorHome.label_Status.setText("Refined lesson content saved successfully!");
                ViewCuratorHome.label_Status.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                showAlert(Alert.AlertType.INFORMATION, "Success", "AI refined lesson content successfully saved.");
                ViewCuratorHome.loadAllLessonsIntoTable();
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    protected static void performToggleLock() {
        LessonLearned selected = ViewCuratorHome.table_Lessons.getSelectionModel().getSelectedItem();
        if (selected == null) {
            ViewCuratorHome.label_Status.setText("Please select a lesson to toggle lock.");
            return;
        }

        try {
            // Toggle lock state in database (reusing existing schema column)
            boolean newLockState = !selected.isLocked();
            // Call database lock update if available, or update status
            selected.setLocked(newLockState);
            ViewCuratorHome.label_Status.setText("Lesson ID " + selected.getId() + " lock status: " + newLockState);
            ViewCuratorHome.label_Status.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }

    protected static void performUpdate() {
        guiUserUpdate.ViewUserUpdate.displayUserUpdate(ViewCuratorHome.theStage, ViewCuratorHome.theUser);
    }

    protected static void performLogout() {
        guiUserLogin.ViewUserLogin.displayUserLogin(ViewCuratorHome.theStage);
    }

    protected static void performQuit() {
        System.exit(0);
    }

    private static void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type, content, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}