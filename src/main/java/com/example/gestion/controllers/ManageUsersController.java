package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.User.UserRole;
import com.example.gestion.service.UserService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.time.format.DateTimeFormatter;

/** Administrator screen to manage application users. */
public class ManageUsersController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> idCol;
    @FXML private TableColumn<User, String> usernameCol;
    @FXML private TableColumn<User, String> roleCol;
    @FXML private TableColumn<User, String> createdCol;

    private User currentUser;

    @FXML
    public void initialize() {
        idCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getId())));
        usernameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        roleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRole().getDisplayName()));
        createdCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getRegistrationDate().format(DATE_FORMAT)));
        usersTable.setPlaceholder(new Label("Aucun utilisateur"));
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
        reload();
    }

    private void reload() {
        usersTable.setItems(FXCollections.observableArrayList(UserService.getAllUsers()));
    }

    private User selected() {
        User u = usersTable.getSelectionModel().getSelectedItem();
        if (u == null) UiUtils.warning("Veuillez sélectionner un utilisateur.");
        return u;
    }

    @FXML
    private void handleAdd() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Nouvel utilisateur");
        dialog.setHeaderText("Créer un utilisateur");
        dialog.initOwner(UiUtils.windowOf(usersTable));
        UiUtils.styleDialog(dialog);
        ButtonType create = new ButtonType("Créer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);

        TextField username = new TextField();
        PasswordField password = new PasswordField();
        ComboBox<UserRole> role = new ComboBox<>(FXCollections.observableArrayList(UserRole.values()));
        role.setValue(UserRole.USER);
        Label error = new Label();
        error.getStyleClass().add("error-label");
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 10, 0, 10));
        grid.addRow(0, new Label("Nom d'utilisateur"), username);
        grid.addRow(1, new Label("Mot de passe"), password);
        grid.addRow(2, new Label("Rôle"), role);
        grid.add(error, 0, 3, 2, 1);
        dialog.getDialogPane().setContent(grid);

        Button createButton = (Button) dialog.getDialogPane().lookupButton(create);
        createButton.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                UserService.register(username.getText(), password.getText(), role.getValue());
            } catch (IllegalArgumentException ex) {
                error.setText(ex.getMessage());
                e.consume();
            }
        });
        dialog.showAndWait();
        reload();
    }

    @FXML
    private void handleToggleRole() {
        User u = selected();
        if (u == null) return;
        UserRole newRole = u.isAdmin() ? UserRole.USER : UserRole.ADMIN;
        if (u.isAdmin() && UserService.countAdmins() <= 1) {
            UiUtils.warning("Impossible : il doit rester au moins un administrateur.");
            return;
        }
        if (u.getId() == currentUser.getId()) {
            UiUtils.warning("Vous ne pouvez pas modifier votre propre rôle.");
            return;
        }
        if (UiUtils.confirm("Changer le rôle", "Passer « " + u.getUsername() + " » en "
                + newRole.getDisplayName() + " ?")) {
            UserService.updateRole(u.getId(), newRole);
            reload();
        }
    }

    @FXML
    private void handleResetPassword() {
        User u = selected();
        if (u == null) return;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Réinitialiser le mot de passe");
        dialog.setHeaderText("Nouveau mot de passe pour « " + u.getUsername() + " »");
        dialog.initOwner(UiUtils.windowOf(usersTable));
        UiUtils.styleDialog(dialog);
        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        PasswordField password = new PasswordField();
        Label error = new Label();
        error.getStyleClass().add("error-label");
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 10, 0, 10));
        grid.addRow(0, new Label("Mot de passe"), password);
        grid.add(error, 0, 1, 2, 1);
        dialog.getDialogPane().setContent(grid);
        Button saveButton = (Button) dialog.getDialogPane().lookupButton(save);
        saveButton.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                UserService.resetPassword(u.getId(), password.getText());
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage());
                e.consume();
            }
        });
        dialog.showAndWait().filter(b -> b == save)
                .ifPresent(b -> UiUtils.info("Mot de passe réinitialisé."));
    }

    @FXML
    private void handleDelete() {
        User u = selected();
        if (u == null) return;
        if (u.getId() == currentUser.getId()) {
            UiUtils.warning("Vous ne pouvez pas supprimer votre propre compte.");
            return;
        }
        if (u.isAdmin() && UserService.countAdmins() <= 1) {
            UiUtils.warning("Impossible : il doit rester au moins un administrateur.");
            return;
        }
        if (UiUtils.confirm("Supprimer « " + u.getUsername() + " » ?",
                "Tous ses comptes, transactions et budgets seront supprimés définitivement.")) {
            UserService.deleteUser(u.getId());
            reload();
        }
    }

    @FXML
    private void handleClose() {
        UiUtils.close(usersTable);
    }
}
