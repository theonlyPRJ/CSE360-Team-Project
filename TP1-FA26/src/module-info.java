module FoundationsF26 {
	requires javafx.controls;
	requires java.sql;
	
	requires org.junit.jupiter.api;
//	exports guiStaffCurator;
	exports testing;
	
	opens applicationMain to javafx.graphics, javafx.fxml;
	opens guiAdminHome to javafx.base, javafx.controls;
}
