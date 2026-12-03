package guiCurator;

import java.sql.SQLException;
import java.util.List;

import database.Database;
import entityClasses.LessonLearned;
import entityClasses.User;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/*******
 * <p> Title: ViewCuratorLockingPane Class. </p>
 * 
 * <p> Description: JavaFX workspace tab for TP3 Epic 5 (US-S5.1 and US-S5.2). Allows
 * a Curator or Staff member to view all lessons, apply or clear full-lesson locks and
 * field-level locks (title, description, category, experience), and attach an optional
 * lock reason persisted to the H2 database. </p>
 * 
 * <p> Tested By: {@code testing.Epic5LockingJUnitTest},
 * {@code testing.ContributorTestingAutomation}, and Manual Tests MT-01 through MT-04. </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2026 </p>
 * 
 * @author Sanidhya Tiwari
 * @version 1.00 2026-12-02 Curator GUI tab for Epic 5 field-level and full-lesson locking.
 */
public class ViewCuratorLockingPane extends VBox {

    private final Database database;
    private final User curatorUser;

    private final TableView<LessonLearned> lessonTable = new TableView<>();
    private final ObservableList<LessonLearned> lessonItems = FXCollections.observableArrayList();

    private final CheckBox chkFullLock = new CheckBox("Lock Full Lesson (Blocks all edits and deletion)");
    private final CheckBox chkTitleLock = new CheckBox("Lock Title");
    private final CheckBox chkDescriptionLock = new CheckBox("Lock Description");
    private final CheckBox chkCategoryLock = new CheckBox("Lock Category");
    private final CheckBox chkExperienceLock = new CheckBox("Lock Experience / Effort");

    private final TextField txtLockReason = new TextField();
    private final Label lblStatus = new Label("Select a lesson from the table to manage its lock settings.");

    /**
     * Constructs the Curator Epic 5 locking tab.
     * 
     * @param database shared H2 database instance
     * @param curatorUser currently logged-in Curator user
     * @param initialLessons initial list of lessons loaded from database
     */
    public ViewCuratorLockingPane(Database database, User curatorUser, List<LessonLearned> initialLessons) {
        this.database = database;
        this.curatorUser = curatorUser;

        setSpacing(12);
        setPadding(new Insets(16));

        Label lblHeader = new Label("Epic 5: Full-Lesson and Field-Level Locking (US-S5.1 & US-S5.2)");
        lblHeader.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        configureTable();
        if (initialLessons != null) {
            lessonItems.setAll(initialLessons);
        }

        // Disable individual field checkboxes visually when full lock is checked
        chkFullLock.selectedProperty().addListener((obs, oldVal, fullLocked) -> {
            chkTitleLock.setDisable(fullLocked);
            chkDescriptionLock.setDisable(fullLocked);
            chkCategoryLock.setDisable(fullLocked);
            chkExperienceLock.setDisable(fullLocked);
        });

        HBox fieldChecksRow = new HBox(16, chkTitleLock, chkDescriptionLock, chkCategoryLock, chkExperienceLock);

        Label lblReason = new Label("Lock Reason (optional):");
        txtLockReason.setPromptText("Enter reason shown to contributor (e.g., Graded and finalized for TP3)");
        HBox.setHgrow(txtLockReason, Priority.ALWAYS);
        HBox reasonRow = new HBox(10, lblReason, txtLockReason);

        Button btnSaveLocks = new Button("Save Lock Settings");
        btnSaveLocks.setOnAction(e -> handleSaveLocks());

        Button btnUnlockAll = new Button("Clear All Locks");
        btnUnlockAll.setOnAction(e -> handleClearAllLocks());

        Button btnRefresh = new Button("Refresh Lessons");
        btnRefresh.setOnAction(e -> refreshLessons());

        HBox buttonRow = new HBox(12, btnSaveLocks, btnUnlockAll, btnRefresh);
        lblStatus.setStyle("-fx-font-weight: bold;");

        getChildren().addAll(
                lblHeader,
                lessonTable,
                chkFullLock,
                fieldChecksRow,
                reasonRow,
                buttonRow,
                lblStatus
        );
    }

    @SuppressWarnings("unchecked")
    private void configureTable() {
        TableColumn<LessonLearned, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getId()).asObject());
        colId.setPrefWidth(60);

        TableColumn<LessonLearned, String> colTitle = new TableColumn<>("Title");
        colTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colTitle.setPrefWidth(260);

        TableColumn<LessonLearned, String> colAuthor = new TableColumn<>("Author");
        colAuthor.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAuthor()));
        colAuthor.setPrefWidth(130);

        TableColumn<LessonLearned, String> colStatus = new TableColumn<>("Lock Status");
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(formatLockSummary(c.getValue())));
        colStatus.setPrefWidth(260);

        TableColumn<LessonLearned, String> colReason = new TableColumn<>("Lock Reason");
        colReason.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getLockReason() != null ? c.getValue().getLockReason() : ""));
        colReason.setPrefWidth(320);

        lessonTable.getColumns().addAll(colId, colTitle, colAuthor, colStatus, colReason);
        lessonTable.setItems(lessonItems);
        lessonTable.setPrefHeight(360);

        lessonTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                populateControlsFromLesson(selected);
            }
        });
    }

    private void populateControlsFromLesson(LessonLearned lesson) {
        chkFullLock.setSelected(lesson.isLocked());
        chkTitleLock.setSelected(lesson.isTitleLocked());
        chkDescriptionLock.setSelected(lesson.isDescriptionLocked());
        chkCategoryLock.setSelected(lesson.isCategoryLocked());
        chkExperienceLock.setSelected(lesson.isExperienceLocked());
        txtLockReason.setText(lesson.getLockReason() != null ? lesson.getLockReason() : "");
        lblStatus.setText("Selected Lesson #" + lesson.getId() + " (" + formatLockSummary(lesson) + ")");
    }

    private void handleSaveLocks() {
        LessonLearned selected = lessonTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Lesson Selected", "Please select a lesson from the table first.");
            return;
        }
        String curatorName = (curatorUser != null && curatorUser.getUserName() != null)
                ? curatorUser.getUserName()
                : "Curator";
        String reason = txtLockReason.getText() != null ? txtLockReason.getText().trim() : "";

        try {
            int id = selected.getId();
            database.updateFullLessonLock(id, chkFullLock.isSelected(), reason, curatorName);
            database.updateFieldLock(id, "title", chkTitleLock.isSelected(), reason, curatorName);
            database.updateFieldLock(id, "description", chkDescriptionLock.isSelected(), reason, curatorName);
            database.updateFieldLock(id, "category", chkCategoryLock.isSelected(), reason, curatorName);
            database.updateFieldLock(id, "experience", chkExperienceLock.isSelected(), reason, curatorName);

            refreshLessons();
            reselectById(id);
            lblStatus.setText("Saved lock settings for Lesson #" + id + ".");
        } catch (SQLException ex) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to save lock settings: " + ex.getMessage());
        }
    }

    private void handleClearAllLocks() {
        LessonLearned selected = lessonTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Lesson Selected", "Please select a lesson from the table first.");
            return;
        }
        String curatorName = (curatorUser != null && curatorUser.getUserName() != null)
                ? curatorUser.getUserName()
                : "Curator";

        try {
            int id = selected.getId();
            database.updateFullLessonLock(id, false, "", curatorName);
            database.updateFieldLock(id, "title", false, "", curatorName);
            database.updateFieldLock(id, "description", false, "", curatorName);
            database.updateFieldLock(id, "category", false, "", curatorName);
            database.updateFieldLock(id, "experience", false, "", curatorName);

            refreshLessons();
            reselectById(id);
            lblStatus.setText("Cleared all locks on Lesson #" + id + ".");
        } catch (SQLException ex) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to clear locks: " + ex.getMessage());
        }
    }

    /**
     * Reloads all lessons from the H2 database so newly created or updated lessons appear.
     */
    public void refreshLessons() {
        try {
            if (database != null) {
                lessonItems.setAll(database.getAllLessons());
            }
        } catch (SQLException ex) {
            lblStatus.setText("Error refreshing lessons: " + ex.getMessage());
        }
    }

    private void reselectById(int id) {
        for (LessonLearned item : lessonItems) {
            if (item.getId() == id) {
                lessonTable.getSelectionModel().select(item);
                break;
            }
        }
    }

    private String formatLockSummary(LessonLearned lesson) {
        if (lesson.isLocked()) {
            return "FULL LESSON LOCKED";
        }
        StringBuilder sb = new StringBuilder();
        if (lesson.isTitleLocked()) sb.append("Title, ");
        if (lesson.isDescriptionLocked()) sb.append("Description, ");
        if (lesson.isCategoryLocked()) sb.append("Category, ");
        if (lesson.isExperienceLocked()) sb.append("Experience, ");
        if (sb.length() == 0) {
            return "Unlocked";
        }
        sb.setLength(sb.length() - 2);
        return "Partial Lock (" + sb + ")";
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type, content, javafx.scene.control.ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
