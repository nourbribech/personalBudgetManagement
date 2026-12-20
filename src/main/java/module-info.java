module com.example.gestion {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires javafx.graphics;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.bootstrapfx.core;

    requires java.sql;

    opens com.example.gestion to javafx.fxml;
    opens com.example.gestion.controllers to javafx.fxml;
    opens com.example.gestion.account to javafx.base;
    opens com.example.gestion.User to javafx.base;
    opens com.example.gestion.transaction to javafx.base;
    opens com.example.gestion.budgetisation to javafx.base;

    exports com.example.gestion;
    exports com.example.gestion.controllers;
}
