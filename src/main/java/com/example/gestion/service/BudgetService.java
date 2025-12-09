package com.example.gestion.service;

import com.example.gestion.budgetisation.Budget;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class BudgetService {

    private static BudgetService instance;

    // Use ObservableList instead of ArrayList to update dynamically
    private final ObservableList<Budget> budgets = FXCollections.observableArrayList();

    private BudgetService() {}

    public static BudgetService getInstance() {
        if (instance == null) {
            instance = new BudgetService();
        }
        return instance;
    }

    public void addBudget(Budget budget) {
        budgets.add(budget); // TableView will update automatically
    }

    public ObservableList<Budget> getBudgets() {
        return budgets; // Return the observable list
    }
}
