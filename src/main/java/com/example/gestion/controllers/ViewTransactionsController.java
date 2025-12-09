package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.budgetisation.Category;
import com.example.gestion.service.TransactionService;
import com.example.gestion.transaction.Transaction;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.collections.FXCollections;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ViewTransactionsController {

    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, String> dateColumn;
    @FXML private TableColumn<Transaction, String> descColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> typeColumn;
    @FXML private TableColumn<Transaction, Number> amountColumn;

    @FXML private ComboBox<String> typeFilterCombo;
    @FXML private ComboBox<String> categoryFilterCombo;

    @FXML private DatePicker startDateFilter;
    @FXML private DatePicker endDateFilter;

    @FXML private Button applyFilterButton;
    @FXML private Button resetFilterButton;

    private User currentUser;
    private final List<Transaction> originalTransactions = new ArrayList<>();


    // ---------------------------
    // RECEIVES USER FROM DASHBOARD
    // ---------------------------
    public void setUser(User user) {
        this.currentUser = user;
        loadTransactionsForUser();
        setupFilters();
    }


    // ---------------------------
    // LOAD ALL TRANSACTIONS FOR ALL ACCOUNTS
    // ---------------------------
    private void loadTransactionsForUser() {
        originalTransactions.clear();

        TransactionService ts = TransactionService.getInstance();

        if (currentUser == null) return;

        // User ALWAYS has a list of accounts
        for (Account acc : currentUser.getAccounts()) {
            originalTransactions.addAll(
                    ts.getTransactionsForAccount(acc.getAccountId())
            );
        }

        transactionTable.setItems(FXCollections.observableArrayList(originalTransactions));
    }


    // ---------------------------
    // TABLE COLUMN MAPPINGS
    // ---------------------------
    @FXML


        public void initialize() {

            dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
            descColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
            categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
            typeColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
            amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        }



    // ---------------------------
    // FILTER SETUP
    // ---------------------------
    private void setupFilters() {

        typeFilterCombo.setItems(FXCollections.observableArrayList(
                "Tous", "Income", "Expense", "Transfer"
        ));
        typeFilterCombo.getSelectionModel().select("Tous");

        List<String> categories = originalTransactions.stream()
                .map(t -> t.getCategory().name())  // or toString() if you overrode it
                .distinct()
                .collect(Collectors.toList());

// Add "Toutes" as the first item
        categories.add(0, "Toutes");

// Set items in ComboBox
        categoryFilterCombo.setItems(FXCollections.observableArrayList(categories));
        categoryFilterCombo.getSelectionModel().select("Toutes");

    }


    // ---------------------------
    // APPLY FILTERS
    // ---------------------------
    private void applyFilters() {
        List<Transaction> filtered = new ArrayList<>(originalTransactions);

        // Type
        String typeFilter = typeFilterCombo.getValue();
        if (!typeFilter.equals("Tous")) {
            filtered = filtered.stream()
                    .filter(t -> t.getType().equalsIgnoreCase(typeFilter))
                    .collect(Collectors.toList());
        }

        // Category
        String categoryFilter = categoryFilterCombo.getValue();
        if (!categoryFilter.equals("Toutes")) {
            filtered = filtered.stream()
                    .filter(t -> t.getCategory().name().equalsIgnoreCase(categoryFilter))
                    .collect(Collectors.toList());
        }


        // Dates
        LocalDate start = startDateFilter.getValue();
        LocalDate end = endDateFilter.getValue();

        if (start != null) {
            filtered = filtered.stream()
                    .filter(t -> !t.getDate().toLocalDate().isBefore(start))
                    .collect(Collectors.toList());
        }

        if (end != null) {
            filtered = filtered.stream()
                    .filter(t -> !t.getDate().toLocalDate().isAfter(end))
                    .collect(Collectors.toList());
        }


        transactionTable.setItems(FXCollections.observableArrayList(filtered));
    }


    // ---------------------------
    // RESET FILTERS
    // ---------------------------
    private void resetFilters() {
        typeFilterCombo.getSelectionModel().select("Tous");
        categoryFilterCombo.getSelectionModel().select("Toutes");
        startDateFilter.setValue(null);
        endDateFilter.setValue(null);

        transactionTable.setItems(FXCollections.observableArrayList(originalTransactions));
    }
}
