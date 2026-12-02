package guiCurator;

import database.Database;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

/*******
 * <p> Title: ControllerCurator Class. </p>
 * 
 * <p> Description: Controller handling unified Curator workflow navigation and session actions. </p>
 * 
 * @author Junbo You, Pranjal Singh
 */
public class ControllerCurator {

    private static Database theDatabase = applicationMain.FoundationsMain.database;

    public ControllerCurator() {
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