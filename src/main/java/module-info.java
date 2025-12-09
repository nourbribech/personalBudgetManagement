module com.example.gestion {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.bootstrapfx.core;
    requires javafx.graphics;

    requires java.sql;
    opens com.example.gestion to javafx.fxml;
    opens com.example.gestion.controllers to javafx.fxml;

    exports com.example.gestion;

}