package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.User.UserRole;
import com.example.gestion.service.UserService;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Button cancelButton;
    @FXML private Hyperlink registerLink;
    @FXML private Label errorLabel;

    @FXML
    public void initialize() {
        errorLabel.setText("");
        loginButton.setOnAction(e -> handleLogin());
        cancelButton.setOnAction(e -> UiUtils.close(cancelButton));
        registerLink.setOnAction(e -> handleRegister());
        usernameField.textProperty().addListener((o, a, b) -> errorLabel.setText(""));
        passwordField.textProperty().addListener((o, a, b) -> errorLabel.setText(""));
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Veuillez remplir tous les champs.");
            return;
        }

        User user = UserService.login(username, password);
        if (user == null) {
            errorLabel.setText("Nom d'utilisateur ou mot de passe incorrect.");
            passwordField.clear();
            passwordField.requestFocus();
            return;
        }
        openDashboard(user);
    }

    private void openDashboard(User user) {
        DashboardController controller = UiUtils.openWindow("Dashboard.fxml",
                "Gestion Budgétaire — " + user.getUsername(), null,
                (DashboardController c) -> c.setUser(user));
        if (controller != null) {
            ((Stage) loginButton.getScene().getWindow()).close();
        }
    }

    /** Sign-up dialog: creates a standard user and pre-fills the login form. */
    private void handleRegister() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Créer un compte");
        dialog.setHeaderText("Nouvel utilisateur");
        dialog.initOwner(loginButton.getScene().getWindow());
        UiUtils.styleDialog(dialog);

        ButtonType create = new ButtonType("Créer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);

        TextField username = new TextField();
        username.setPromptText("3 à 30 caractères");
        PasswordField password = new PasswordField();
        password.setPromptText("Au moins " + UserService.MIN_PASSWORD_LENGTH + " caractères");
        PasswordField confirm = new PasswordField();
        Label error = new Label();
        error.getStyleClass().add("error-label");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 10, 0, 10));
        grid.addRow(0, new Label("Nom d'utilisateur"), username);
        grid.addRow(1, new Label("Mot de passe"), password);
        grid.addRow(2, new Label("Confirmation"), confirm);
        grid.add(error, 0, 3, 2, 1);
        dialog.getDialogPane().setContent(grid);

        // Validate before closing the dialog
        Button createButton = (Button) dialog.getDialogPane().lookupButton(create);
        createButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (!password.getText().equals(confirm.getText())) {
                error.setText("Les mots de passe ne correspondent pas.");
                event.consume();
                return;
            }
            try {
                UserService.register(username.getText(), password.getText(), UserRole.USER);
            } catch (IllegalArgumentException ex) {
                error.setText(ex.getMessage());
                event.consume();
            }
        });

        dialog.showAndWait().filter(b -> b == create).ifPresent(b -> {
            usernameField.setText(username.getText().trim());
            passwordField.clear();
            passwordField.requestFocus();
            UiUtils.info("Compte créé avec succès. Vous pouvez maintenant vous connecter.");
        });
    }
}
