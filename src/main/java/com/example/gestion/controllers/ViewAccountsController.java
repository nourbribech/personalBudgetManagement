package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.service.AccountService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.io.IOException;

public class ViewAccountsController {

    @FXML private TableView<Account> accountsTable;
    @FXML private TableColumn<Account, String> accountNameCol;
    @FXML private TableColumn<Account, String> accountTypeCol;
    @FXML private TableColumn<Account, String> currencyCol;
    @FXML private TableColumn<Account, String> balanceCol;
    @FXML private TableColumn<Account, String> statusCol;
    @FXML private TableColumn<Account, String> creationDateCol;

    @FXML private Button addAccountButton;

    private final AccountService accountService = AccountService.getInstance();
    private ObservableList<Account> accountList = FXCollections.observableArrayList();

    private User currentUser;

    @FXML
    public void initialize() {
        // Bind columns
        accountNameCol.setCellValueFactory(new PropertyValueFactory<>("accountName"));
        accountTypeCol.setCellValueFactory(new PropertyValueFactory<>("accountType"));
        currencyCol.setCellValueFactory(new PropertyValueFactory<>("currency"));
        balanceCol.setCellValueFactory(new PropertyValueFactory<>("balance"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        creationDateCol.setCellValueFactory(new PropertyValueFactory<>("creationDate"));

        // Set table items
        accountsTable.setItems(accountList);

        // Button action
        addAccountButton.setOnAction(e -> openAddAccountDialog());
    }

    /**
     * This method must be called from DashboardController to set the current user.
     */
    public void setUser(User user) {
        this.currentUser = user;
        loadAccountsForUser();
    }

    private void loadAccountsForUser() {
        accountList.clear();
        if (currentUser != null) {
            accountList.addAll(currentUser.getAccounts());
        }
    }

    private void openAddAccountDialog() {
        if (currentUser == null) {
            System.err.println("No user set! Cannot add account.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/gestion/AddAccount.fxml"));
            Scene scene = new Scene(loader.load());
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Ajouter un compte");

            // Pass current user to AddAccountController
            AddAccountController controller = loader.getController();
            controller.setUser(currentUser);

            stage.showAndWait();

            // Refresh table after adding
            loadAccountsForUser();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
