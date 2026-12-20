package com.example.gestion;

import com.example.gestion.controllers.UiUtils;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Launcher extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        // Creates missing tables/columns, keeps existing data
        Database.initializeSafe();

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/gestion/Login.fxml"));
        Scene scene = new Scene(loader.load());
        UiUtils.applyStyles(scene);
        stage.setScene(scene);
        stage.setTitle("Gestion — Connexion");
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        Application.launch(Launcher.class, args);
    }
}
