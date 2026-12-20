package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.budgetisation.Budget;
import com.example.gestion.budgetisation.BudgetPeriod;
import com.example.gestion.budgetisation.BudgetRules;
import com.example.gestion.budgetisation.BudgetStatus;
import com.example.gestion.service.AccountService;
import com.example.gestion.service.BudgetService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class AddBudgetController {

    @FXML private TextField budgetNameField;
    @FXML private TextField descriptionField;
    @FXML private ComboBox<BudgetPeriod> periodCombo;
    @FXML private TextField incomeField;
    @FXML private TextField savingsTargetField;
    @FXML private Label limitPreviewLabel;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ListView<Account> accountsList;

    @FXML private CheckBox allowOverBudgetCheck;
    @FXML private CheckBox autoAdjustCheck;
    @FXML private CheckBox rolloverCheck;
    @FXML private TextField alertThresholdField;
    @FXML private TextField gracePeriodField;

    @FXML private Button createBudgetButton;

    private final BudgetService budgetService = BudgetService.getInstance();
    private User currentUser;

    @FXML
    public void initialize() {
        createBudgetButton.setOnAction(e -> handleCreateBudget());

        incomeField.setTextFormatter(UiUtils.decimalFormatter());
        savingsTargetField.setTextFormatter(UiUtils.decimalFormatter());
        alertThresholdField.setTextFormatter(UiUtils.percentFormatter());
        gracePeriodField.setTextFormatter(UiUtils.integerFormatter());
        alertThresholdField.setText("80");

        periodCombo.getItems().addAll(BudgetPeriod.values());
        periodCombo.setValue(BudgetPeriod.MONTHLY);
        startDatePicker.setValue(LocalDate.now().withDayOfMonth(1));
        periodCombo.valueProperty().addListener((o, a, b) -> updateEndDate());
        startDatePicker.valueProperty().addListener((o, a, b) -> updateEndDate());
        updateEndDate();

        incomeField.textProperty().addListener((o, a, b) -> updateLimitPreview());
        savingsTargetField.textProperty().addListener((o, a, b) -> updateLimitPreview());
        updateLimitPreview();

        accountsList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        accountsList.setCellFactory(l -> UiUtils.simpleCell(a ->
                a.getAccountName() + " (" + a.getCurrency().getCurrencyCode() + ")"));
        accountsList.setPlaceholder(new Label("Aucun compte actif"));
    }

    public void setUser(User user) {
        this.currentUser = user;
        accountsList.getItems().setAll(AccountService.getInstance().getAccountsForUser(user));
    }

    /** Fills the end date from the period; the end date stays editable only for custom periods. */
    private void updateEndDate() {
        BudgetPeriod period = periodCombo.getValue();
        LocalDate end = period != null ? period.endDateFrom(startDatePicker.getValue()) : null;
        boolean custom = period == null || period == BudgetPeriod.CUSTOM;
        endDatePicker.setDisable(!custom);
        if (!custom) {
            endDatePicker.setValue(end);
        }
    }

    private void updateLimitPreview() {
        try {
            BigDecimal income = UiUtils.parseAmount(incomeField.getText(), BigDecimal.ZERO);
            BigDecimal savings = UiUtils.parseAmount(savingsTargetField.getText(), BigDecimal.ZERO);
            limitPreviewLabel.setText("Limite de dépenses : " + UiUtils.money(income.subtract(savings).max(BigDecimal.ZERO)));
        } catch (NumberFormatException e) {
            limitPreviewLabel.setText("");
        }
    }

    private void handleCreateBudget() {
        String name = budgetNameField.getText().trim();
        if (name.isEmpty()) {
            UiUtils.error("Le nom du budget est obligatoire.");
            return;
        }
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        if (start == null || end == null) {
            UiUtils.error("Veuillez sélectionner une période valide.");
            return;
        }
        if (end.isBefore(start)) {
            UiUtils.error("La date de fin doit être après la date de début.");
            return;
        }

        BigDecimal income;
        BigDecimal savings;
        double threshold;
        int grace;
        try {
            if (incomeField.getText().isBlank()) {
                UiUtils.error("Le revenu prévu est obligatoire.");
                return;
            }
            income = UiUtils.parseAmount(incomeField.getText(), BigDecimal.ZERO);
            savings = UiUtils.parseAmount(savingsTargetField.getText(), BigDecimal.ZERO);
            threshold = alertThresholdField.getText().isBlank() ? 0
                    : Double.parseDouble(alertThresholdField.getText().replace(',', '.'));
            grace = gracePeriodField.getText().isBlank() ? 0 : Integer.parseInt(gracePeriodField.getText());
        } catch (NumberFormatException ex) {
            UiUtils.error("Veuillez saisir des valeurs numériques valides.");
            return;
        }
        if (income.signum() <= 0) {
            UiUtils.error("Le revenu prévu doit être supérieur à 0.");
            return;
        }
        if (savings.compareTo(income) > 0) {
            UiUtils.error("L'objectif d'épargne ne peut pas dépasser le revenu prévu.");
            return;
        }
        if (threshold > 100) {
            UiUtils.error("Le seuil d'alerte doit être compris entre 0 et 100 %.");
            return;
        }

        BudgetRules rules = new BudgetRules(
                allowOverBudgetCheck.isSelected(),
                autoAdjustCheck.isSelected(),
                rolloverCheck.isSelected(),
                threshold,
                grace);

        List<String> linkedAccounts = accountsList.getSelectionModel().getSelectedItems().stream()
                .map(Account::getAccountId)
                .toList();

        Budget budget = new Budget(
                UUID.randomUUID().toString(),
                name,
                descriptionField.getText().isBlank() ? null : descriptionField.getText().trim(),
                periodCombo.getValue(),
                start,
                end,
                income,
                savings,
                BudgetStatus.ACTIVE,
                linkedAccounts,
                rules);
        if (currentUser != null) {
            budget.setUserId(currentUser.getId());
        }

        try {
            budgetService.addBudget(budget);
            UiUtils.info("Budget « " + name + " » créé avec succès.");
            UiUtils.close(createBudgetButton);
        } catch (RuntimeException e) {
            UiUtils.error(e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        UiUtils.close(createBudgetButton);
    }
}
