package com.example.gestion.controllers;

import com.example.gestion.service.UserService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import java.io.IOException;
import java.net.URL;
public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Button cancelButton;

    @FXML
    private Label errorLabel;

    @FXML
    public void initialize() {
        errorLabel.setText("");

        loginButton.setOnAction(e -> handleLogin());
        cancelButton.setOnAction(e -> handleCancel());
    }

    private void openDashboard() {
        try {
            // Method 1: Use the same approach as in Login.java
            FXMLLoader loader = new FXMLLoader(LoginController.class.getResource("/com/example/gestion/Dashboard.fxml"));

            // Method 2: Alternative approach with absolute path
            // FXMLLoader loader = new FXMLLoader(getClass().getClassLoader().getResource("com/example/gestion/Dashboard.fxml"));

            // Debug: Print the resource URL
            System.out.println("Resource URL: " + LoginController.class.getResource("/com/example/gestion/Dashboard.fxml"));

            Scene scene = new Scene(loader.load());
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Personal Budget Manager");
            stage.show();

            // Close the login window
            Stage loginStage = (Stage) loginButton.getScene().getWindow();
            loginStage.close();
        } catch (Exception e) {
            URL url = LoginController.class.getResource("/com/example/gestion/Dashboard.fxml");
            System.out.println(url); // should print a valid URL, not null

            e.printStackTrace();
            errorLabel.setText("Failed to load dashboard");

            // Show detailed error
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText("Cannot load dashboard");
            alert.setContentText("Dashboard.fxml not found or cannot be loaded.\n" +
                    "Please check if the file exists in:\n" +
                    "src/main/resources/com/example/gestion/\n\n" +
                    "Error: " + e.getMessage());
            alert.show();
        }
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Veuillez remplir tous les champs !");
            return;
        }

        boolean valid = UserService.validateLogin(username, password);
        if (valid) {
            errorLabel.setText("Connexion réussie !");
            System.out.println("Connexion réussie : " + username);
            openDashboard();
        } else {
            errorLabel.setText("Nom d'utilisateur ou mot de passe incorrect !");
        }
    }

    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }
}