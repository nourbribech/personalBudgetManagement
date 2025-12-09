package com.example.gestion.controllers;

import com.example.gestion.budgetisation.*;
import com.example.gestion.service.BudgetService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;

public class AddBudgetController {

    @FXML private TextField budgetNameField;
    @FXML private TextField incomeField;
    @FXML private TextField savingsTargetField;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;

    @FXML private CheckBox allowOverBudgetCheck;
    @FXML private CheckBox autoAdjustCheck;
    @FXML private CheckBox rolloverCheck;

    @FXML private TextField alertThresholdField;
    @FXML private TextField gracePeriodField;

    @FXML private Button createBudgetButton;

    private final BudgetService budgetService = BudgetService.getInstance();

    @FXML
    public void initialize() {
        createBudgetButton.setOnAction(e -> handleCreateBudget());
    }

    private void handleCreateBudget() {

        // --- Validation de base ---
        String name = budgetNameField.getText().trim();
        if (name.isEmpty()) {
            showError("Le nom du budget est obligatoire.");
            return;
        }

        if (startDatePicker.getValue() == null || endDatePicker.getValue() == null) {
            showError("Veuillez sélectionner une période valide.");
            return;
        }

        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();

        if (end.isBefore(start)) {
            showError("La date de fin doit être après la date de début.");
            return;
        }

        BigDecimal income;
        BigDecimal savings;

        try {
            income = new BigDecimal(incomeField.getText().trim());
        } catch (Exception ex) {
            showError("Revenu total invalide.");
            return;
        }

        try {
            savings = new BigDecimal(savingsTargetField.getText().trim());
        } catch (Exception ex) {
            savings = BigDecimal.ZERO; // Optionnel
        }

        // --- Rules ---
        BudgetRules rules = buildRules();

        // --- Création du Budget ---
        Budget budget = new Budget(
                UUID.randomUUID().toString(),
                name,
                null, // description (non utilisée dans ton interface)
                BudgetPeriod.CUSTOM,
                start,
                end,
                income,
                savings,
                BudgetStatus.ACTIVE,
                new ArrayList<>(),
                rules
        );

        budgetService.addBudget(budget);
        showInfo("Budget créé avec succès !");
        closeWindow();
    }

    private BudgetRules buildRules() {
        int threshold = 0;
        int grace = 0;

        try {
            threshold = Integer.parseInt(alertThresholdField.getText().trim());
        } catch (Exception ignored) {}

        try {
            grace = Integer.parseInt(gracePeriodField.getText().trim());
        } catch (Exception ignored) {}

        return new BudgetRules(
                allowOverBudgetCheck.isSelected(),
                autoAdjustCheck.isSelected(),
                rolloverCheck.isSelected(),
                threshold,
                grace
        );
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        alert.showAndWait();
    }

    private void showInfo(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        alert.showAndWait();
    }

    private void closeWindow() {
        Stage stage = (Stage) createBudgetButton.getScene().getWindow();
        stage.close();
    }
}
