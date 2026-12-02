module FoundationsF26 {
	requires javafx.controls;
	requires java.sql;
	requires org.junit.jupiter.api;

	exports applicationMain;
	exports guiCurator;
	exports testing;

	opens applicationMain to javafx.graphics, javafx.fxml;
	opens guiAdminHome to javafx.base, javafx.controls;
	opens guiContributor to javafx.base, javafx.graphics, javafx.controls;
	opens guiCurator to javafx.base, javafx.graphics, javafx.controls;
}