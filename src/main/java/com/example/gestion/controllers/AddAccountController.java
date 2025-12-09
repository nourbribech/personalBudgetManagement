package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.account.*;
import com.example.gestion.service.AccountService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

public class AddAccountController {

    @FXML private ComboBox<String> accountTypeCombo;
    @FXML private TextField accountNameField;
    @FXML private TextField initialBalanceField;
    @FXML private ComboBox<String> currencyCombo;

    @FXML private VBox currentAccountSection;
    @FXML private TextField overdraftField;
    @FXML private TextField monthlyFeeField;

    @FXML private VBox savingsAccountSection;
    @FXML private TextField interestRateField;
    @FXML private TextField minimumBalanceField;

    private final AccountService accountService = AccountService.getInstance();
    private User currentUser; // <- User reference

    @FXML
    public void initialize() {
        // Account types
        accountTypeCombo.getItems().addAll("Courant", "Épargne");

        accountTypeCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isCurrent = "Courant".equals(newVal);
            boolean isSavings = "Épargne".equals(newVal);
            currentAccountSection.setVisible(isCurrent);
            savingsAccountSection.setVisible(isSavings);
        });

        // Currencies
        currencyCombo.getItems().addAll("EUR", "USD", "GBP", "JPY", "CAD");
    }

    /** Set the current user from the calling controller */
    public void setUser(User user) {
        this.currentUser = user;
    }

    /** Called when the "Ajouter le compte" button is pressed */
    @FXML
    private void handleAddAccount() {
        try {
            // VALIDATION
            if (accountTypeCombo.getValue() == null ||
                    accountNameField.getText().isEmpty() ||
                    initialBalanceField.getText().isEmpty() ||
                    currencyCombo.getValue() == null) {

                showAlert(Alert.AlertType.ERROR, "Veuillez remplir tous les champs obligatoires.");
                return;
            }

            String id = UUID.randomUUID().toString();
            String name = accountNameField.getText();
            BigDecimal initialBalance = new BigDecimal(initialBalanceField.getText());
            Currency currency = Currency.getInstance(currencyCombo.getValue());
            String type = accountTypeCombo.getValue();

            Account account;

            // CREATE ACCOUNT BASED ON TYPE
            if ("Courant".equals(type)) {
                BigDecimal overdraft = overdraftField.getText().isEmpty() ? BigDecimal.ZERO
                        : new BigDecimal(overdraftField.getText());
                BigDecimal fee = monthlyFeeField.getText().isEmpty() ? BigDecimal.ZERO
                        : new BigDecimal(monthlyFeeField.getText());

                account = new CurrentAccount(
                        id, name, currency, initialBalance, overdraft, fee, BigDecimal.ZERO
                );

            } else { // "Épargne"
                BigDecimal rate = interestRateField.getText().isEmpty() ? BigDecimal.ZERO
                        : new BigDecimal(interestRateField.getText());
                BigDecimal minBalance = minimumBalanceField.getText().isEmpty() ? BigDecimal.ZERO
                        : new BigDecimal(minimumBalanceField.getText());

                account = new SavingsAccount(
                        id, name, currency, initialBalance, rate, minBalance, 5, BigDecimal.ZERO
                );
            }

            // LINK ACCOUNT TO USER
            if (currentUser != null) {
                currentUser.getAccounts().add(account);
            }

            // SAVE ACCOUNT IN SERVICE
            accountService.addAccount(account);

            showAlert(Alert.AlertType.INFORMATION, "Compte ajouté avec succès !");
            clearFields();

            // CLOSE WINDOW
            accountNameField.getScene().getWindow().hide();

        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Veuillez saisir des valeurs numériques valides.");
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Erreur : " + e.getMessage());
        }
    }

    /** Clear all input fields */
    private void clearFields() {
        accountNameField.clear();
        initialBalanceField.clear();
        overdraftField.clear();
        monthlyFeeField.clear();
        interestRateField.clear();
        minimumBalanceField.clear();
        accountTypeCombo.setValue(null);
        currentAccountSection.setVisible(false);
        savingsAccountSection.setVisible(false);
    }

    /** Show alert popup */
    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
