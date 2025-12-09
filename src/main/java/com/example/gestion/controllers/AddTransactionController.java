package com.example.gestion.controllers;

import com.example.gestion.account.Account;
import com.example.gestion.service.AccountService;
import com.example.gestion.budgetisation.Category;
import com.example.gestion.transaction.Transaction;
import com.example.gestion.service.TransactionService;
import com.example.gestion.transaction.TransactionStatus;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

public class AddTransactionController {

    @FXML
    private ComboBox<String> transactionTypeCombo;

    @FXML
    private TextField amountField;

    @FXML
    private TextField descriptionField;

    @FXML
    private DatePicker datePicker;

    @FXML
    private ComboBox<Category> categoryCombo;

    @FXML
    private ComboBox<Account> accountCombo;

    @FXML
    private VBox expenseSection;

    @FXML
    private VBox incomeSection;

    @FXML
    private VBox transferSection;

    @FXML
    private TextField merchantField;

    @FXML
    private ComboBox<String> paymentMethodCombo;

    @FXML
    private CheckBox taxDeductibleCheck;

    @FXML
    private ComboBox<String> incomeSourceCombo;

    @FXML
    private TextField payerField;

    @FXML
    private CheckBox recurringIncomeCheck;

    @FXML
    private ComboBox<Account> toAccountCombo;

    @FXML
    private TextField transferFeesField;

    @FXML
    private TextField tagsField;

    @FXML
    private TextArea notesArea;

    private final TransactionService transactionService = TransactionService.getInstance();
    private final AccountService accountService = AccountService.getInstance();

    @FXML
    public void initialize() {
        // Transaction types
        transactionTypeCombo.getItems().addAll("Dépense", "Revenu", "Transfert");

        // Accounts
        accountCombo.getItems().addAll(accountService.getAllAccounts());
        toAccountCombo.getItems().addAll(accountService.getAllAccounts());

        // Categories placeholder (replace with your actual categories)
        categoryCombo.getItems().addAll(Category.values());

        // Show/hide sections based on type
        transactionTypeCombo.setOnAction(e -> updateSections());
    }

    private void updateSections() {
        String type = transactionTypeCombo.getValue();
        expenseSection.setVisible("Dépense".equals(type));
        incomeSection.setVisible("Revenu".equals(type));
        transferSection.setVisible("Transfert".equals(type));
    }

    @FXML
    private void addTransaction() {
        try {
            String type = transactionTypeCombo.getValue();
            Account account = accountCombo.getValue();
            BigDecimal amount = new BigDecimal(amountField.getText());
            String description = descriptionField.getText();
            LocalDateTime date = datePicker.getValue().atStartOfDay();
            Category category = categoryCombo.getValue();

            ArrayList<String> tags = new ArrayList<>();
            if (!tagsField.getText().isEmpty()) {
                for (String t : tagsField.getText().split(",")) tags.add(t.trim());
            }

            String notes = notesArea.getText();

            // Generate transaction ID
            String transactionId = "TX-" + System.currentTimeMillis();

            if ("Transfert".equals(type)) {
                Account toAccount = toAccountCombo.getValue();
                BigDecimal fees = transferFeesField.getText().isEmpty() ? BigDecimal.ZERO : new BigDecimal(transferFeesField.getText());

                // Withdraw from source
                Transaction withdrawTx = new Transaction(
                        transactionId,
                        account.getAccountId(),
                        date,
                        amount.negate().subtract(fees),
                        "Transfert vers " + toAccount.getAccountName(),
                        TransactionStatus.COMPLETED,
                        category,
                        tags,
                        notes,
                        true,
                        toAccount.getAccountId(),
                        fees
                );
                account.addTransaction(withdrawTx);

                // Deposit to destination
                Transaction depositTx = new Transaction(
                        transactionId,
                        toAccount.getAccountId(),
                        date,
                        amount,
                        "Transfert depuis " + account.getAccountName(),
                        TransactionStatus.COMPLETED,
                        category,
                        tags,
                        notes,
                        true,
                        account.getAccountId(),
                        BigDecimal.ZERO
                );
                toAccount.addTransaction(depositTx);

                transactionService.addTransaction(withdrawTx);
                transactionService.addTransaction(depositTx);

            } else {
                boolean isTransfer = false;
                String toAccountId = null;
                BigDecimal transferFees = BigDecimal.ZERO;

                Transaction tx = new Transaction(
                        transactionId,
                        account.getAccountId(),
                        date,
                        amount,
                        description,
                        TransactionStatus.COMPLETED,
                        category,
                        tags,
                        notes,
                        isTransfer,
                        toAccountId,
                        transferFees
                );

                account.addTransaction(tx);
                transactionService.addTransaction(tx);
            }

            Alert alert = new Alert(Alert.AlertType.INFORMATION, "Transaction ajoutée avec succès !");
            alert.showAndWait();
            clearForm();

        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Erreur lors de l'ajout de la transaction : " + e.getMessage());
            alert.showAndWait();
        }
    }


    private void clearForm() {
        transactionTypeCombo.setValue(null);
        amountField.clear();
        descriptionField.clear();
        datePicker.setValue(null);
        categoryCombo.setValue(null);
        accountCombo.setValue(null);
        toAccountCombo.setValue(null);
        merchantField.clear();
        paymentMethodCombo.setValue(null);
        taxDeductibleCheck.setSelected(false);
        incomeSourceCombo.setValue(null);
        payerField.clear();
        recurringIncomeCheck.setSelected(false);
        transferFeesField.clear();
        tagsField.clear();
        notesArea.clear();
        updateSections();
    }
}
