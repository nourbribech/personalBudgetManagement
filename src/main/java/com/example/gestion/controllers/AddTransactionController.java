package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.budgetisation.Budget;
import com.example.gestion.budgetisation.Category;
import com.example.gestion.budgetisation.CategoryType;
import com.example.gestion.exception.BudgetExceededException;
import com.example.gestion.exception.InactiveAccountException;
import com.example.gestion.exception.InsufficientFundsException;
import com.example.gestion.service.AccountService;
import com.example.gestion.service.BudgetService;
import com.example.gestion.service.TransactionService;
import com.example.gestion.transaction.Transaction;
import com.example.gestion.transaction.TransactionStatus;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AddTransactionController {

    private static final String EXPENSE = "Dépense";
    private static final String INCOME = "Revenu";
    private static final String TRANSFER = "Transfert";

    @FXML private ComboBox<String> transactionTypeCombo;
    @FXML private TextField amountField;
    @FXML private TextField descriptionField;
    @FXML private DatePicker datePicker;
    @FXML private VBox categoryBox;
    @FXML private ComboBox<Category> categoryCombo;
    @FXML private Label accountLabel;
    @FXML private ComboBox<Account> accountCombo;
    @FXML private VBox expenseSection;
    @FXML private VBox incomeSection;
    @FXML private VBox transferSection;
    @FXML private TextField merchantField;
    @FXML private ComboBox<String> paymentMethodCombo;
    @FXML private CheckBox taxDeductibleCheck;
    @FXML private ComboBox<String> incomeSourceCombo;
    @FXML private TextField payerField;
    @FXML private CheckBox recurringIncomeCheck;
    @FXML private ComboBox<Account> toAccountCombo;
    @FXML private TextField transferFeesField;
    @FXML private TextField tagsField;
    @FXML private TextArea notesArea;

    private final TransactionService transactionService = TransactionService.getInstance();
    private final AccountService accountService = AccountService.getInstance();
    private final BudgetService budgetService = BudgetService.getInstance();
    private User currentUser;

    @FXML
    public void initialize() {
        transactionTypeCombo.getItems().addAll(EXPENSE, INCOME, TRANSFER);
        transactionTypeCombo.getSelectionModel().selectFirst();
        transactionTypeCombo.valueProperty().addListener((o, a, b) -> updateSections());

        paymentMethodCombo.getItems().addAll("Carte bancaire", "Espèces", "Chèque", "Virement", "Prélèvement", "Autre");
        incomeSourceCombo.getItems().addAll("Salaire", "Freelance", "Investissement", "Location", "Vente", "Autre");

        datePicker.setValue(LocalDate.now());
        amountField.setTextFormatter(UiUtils.decimalFormatter());
        transferFeesField.setTextFormatter(UiUtils.decimalFormatter());

        accountCombo.setConverter(UiUtils.accountConverter());
        toAccountCombo.setConverter(UiUtils.accountConverter());

        for (VBox section : List.of(expenseSection, incomeSection, transferSection, categoryBox)) {
            section.managedProperty().bind(section.visibleProperty());
        }
        updateSections();
    }

    public void setUser(User user) {
        this.currentUser = user;
        reloadAccounts();
        if (accountCombo.getItems().isEmpty()) {
            UiUtils.warning("Aucun compte actif. Créez ou réactivez d'abord un compte.");
        }
    }

    /** Selects the given account as source account (used when opened from an account view). */
    public void preselectAccount(String accountId) {
        accountCombo.getItems().stream()
                .filter(a -> a.getAccountId().equals(accountId))
                .findFirst()
                .ifPresent(accountCombo::setValue);
    }

    /** Loads fresh account objects (and balances) from the database, keeping the selection. */
    private void reloadAccounts() {
        if (currentUser == null) return;
        String fromId = accountCombo.getValue() != null ? accountCombo.getValue().getAccountId() : null;
        String toId = toAccountCombo.getValue() != null ? toAccountCombo.getValue().getAccountId() : null;

        List<Account> accounts = accountService.getAccountsForUser(currentUser);
        accountCombo.getItems().setAll(accounts);
        toAccountCombo.getItems().setAll(accounts);
        if (accounts.isEmpty()) return;

        accountCombo.setValue(accounts.stream().filter(a -> a.getAccountId().equals(fromId)).findFirst()
                .orElse(accounts.get(0)));
        toAccountCombo.setValue(accounts.stream().filter(a -> a.getAccountId().equals(toId)).findFirst()
                .orElse(accounts.size() > 1 ? accounts.get(1) : accounts.get(0)));
    }

    private void updateSections() {
        String type = transactionTypeCombo.getValue();
        expenseSection.setVisible(EXPENSE.equals(type));
        incomeSection.setVisible(INCOME.equals(type));
        transferSection.setVisible(TRANSFER.equals(type));
        categoryBox.setVisible(!TRANSFER.equals(type));
        accountLabel.setText(TRANSFER.equals(type) ? "Compte source *" : "Compte *");

        Category previous = categoryCombo.getValue();
        CategoryType categoryType = INCOME.equals(type) ? CategoryType.INCOME : CategoryType.EXPENSE;
        categoryCombo.getItems().setAll(Category.ofType(categoryType));
        categoryCombo.setValue(categoryCombo.getItems().contains(previous) ? previous : categoryCombo.getItems().get(0));
    }

    @FXML
    private void addTransaction() {
        if (!validateInput()) {
            return;
        }
        String type = transactionTypeCombo.getValue();
        Account account = accountCombo.getValue();
        BigDecimal amount = UiUtils.parseAmount(amountField.getText(), BigDecimal.ZERO);
        String description = descriptionField.getText().trim();
        // Keep the time of creation for today's transactions so that the order is preserved
        LocalDate day = datePicker.getValue();
        LocalDateTime date = day.equals(LocalDate.now()) ? LocalDateTime.now().withNano(0) : day.atTime(LocalTime.NOON);
        List<String> tags = Transaction.parseTags(tagsField.getText());
        String notes = buildNotes(type);
        String transactionId = "TX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();

        try {
            switch (type) {
                case TRANSFER -> handleTransfer(transactionId, account, amount, description, date, tags, notes);
                case EXPENSE -> handleExpense(transactionId, account, amount, description, date, tags, notes);
                default -> handleIncome(transactionId, account, amount, description, date, tags, notes);
            }
            UiUtils.close(amountField);
        } catch (InsufficientFundsException | InactiveAccountException | BudgetExceededException e) {
            reloadAccounts(); // discard the in-memory balance changes
            UiUtils.error(e.getMessage());
        } catch (RuntimeException e) {
            reloadAccounts();
            UiUtils.error("Erreur : " + e.getMessage());
        }
    }

    private void handleTransfer(String id, Account from, BigDecimal amount, String description,
                                LocalDateTime date, List<String> tags, String notes)
            throws InsufficientFundsException {
        Account to = toAccountCombo.getValue();
        if (from.getAccountId().equals(to.getAccountId())) {
            throw new IllegalArgumentException("Le compte source et le compte destination doivent être différents.");
        }
        if (!from.getCurrency().equals(to.getCurrency())) {
            throw new IllegalArgumentException("Les transferts entre devises différentes ("
                    + from.getCurrency().getCurrencyCode() + " → " + to.getCurrency().getCurrencyCode()
                    + ") ne sont pas pris en charge.");
        }
        BigDecimal fees = UiUtils.parseAmount(transferFeesField.getText(), BigDecimal.ZERO);
        if (!from.canWithdraw(amount.add(fees))) {
            throw new InsufficientFundsException("Fonds insuffisants sur « " + from.getAccountName()
                    + " » pour " + UiUtils.money(amount.add(fees), from.getCurrency()) + " (frais inclus).");
        }

        List<Transaction> toSave = new ArrayList<>();
        Transaction withdrawal = new Transaction(id + "-W", from.getAccountId(), date, amount.negate(),
                description.isEmpty() ? "Transfert vers " + to.getAccountName() : description,
                TransactionStatus.COMPLETED, Category.OTHER, tags, notes, true, to.getAccountId(), fees);
        Transaction deposit = new Transaction(id + "-D", to.getAccountId(), date, amount,
                description.isEmpty() ? "Transfert depuis " + from.getAccountName() : description,
                TransactionStatus.COMPLETED, Category.OTHER_INCOME, tags, notes, true, from.getAccountId(),
                BigDecimal.ZERO);
        from.addTransaction(withdrawal);
        to.addTransaction(deposit);
        toSave.add(withdrawal);
        toSave.add(deposit);

        // Fees are a real expense, recorded separately so that they appear in the reports
        if (fees.signum() > 0) {
            Transaction fee = new Transaction(id + "-F", from.getAccountId(), date, fees.negate(),
                    "Frais de transfert vers " + to.getAccountName(), TransactionStatus.COMPLETED,
                    Category.UTILITIES, tags, null, false, null, BigDecimal.ZERO);
            from.addTransaction(fee);
            toSave.add(fee);
        }
        transactionService.record(toSave, List.of(from, to));
        UiUtils.info("Transfert de " + UiUtils.money(amount, from.getCurrency()) + " effectué.");
    }

    private void handleExpense(String id, Account account, BigDecimal amount, String description,
                               LocalDateTime date, List<String> tags, String notes)
            throws InsufficientFundsException {
        // Budget rules: refuse the expense if a budget that forbids overspending would be exceeded
        List<Transaction> userTransactions = transactionService.getTransactionsForUser(currentUser.getId());
        List<Budget> budgets = budgetService.findApplicableBudgets(currentUser, account.getAccountId(), date.toLocalDate());
        for (Budget b : budgets) {
            b.checkExpense(budgetService.computeSpent(b, userTransactions), amount);
        }

        Transaction expense = new Transaction(id, account.getAccountId(), date, amount.negate(), description,
                TransactionStatus.COMPLETED, categoryCombo.getValue(), tags, notes, false, null, BigDecimal.ZERO);
        account.addTransaction(expense);
        transactionService.record(List.of(expense), List.of(account));

        // Warn when a budget reaches its alert threshold or is exceeded
        List<String> warnings = new ArrayList<>();
        userTransactions.add(expense);
        for (Budget b : budgets) {
            BigDecimal spent = budgetService.computeSpent(b, userTransactions);
            BigDecimal limit = b.getSpendingLimit();
            if (spent.compareTo(limit) > 0) {
                warnings.add(String.format("• « %s » est dépassé : %s / %s", b.getName(), UiUtils.money(spent), UiUtils.money(limit)));
            } else if (b.getRules().isAlertReached(spent, limit)) {
                warnings.add(String.format("• « %s » a atteint %.0f %% de sa limite (%s / %s)", b.getName(),
                        spent.doubleValue() / limit.doubleValue() * 100, UiUtils.money(spent), UiUtils.money(limit)));
            }
        }
        if (!warnings.isEmpty()) {
            UiUtils.warning("Dépense enregistrée.\n\nAlerte budget :\n" + String.join("\n", warnings));
        }
    }

    private void handleIncome(String id, Account account, BigDecimal amount, String description,
                              LocalDateTime date, List<String> tags, String notes)
            throws InsufficientFundsException {
        Transaction income = new Transaction(id, account.getAccountId(), date, amount, description,
                TransactionStatus.COMPLETED, categoryCombo.getValue(), tags, notes, false, null, BigDecimal.ZERO);
        account.addTransaction(income);
        transactionService.record(List.of(income), List.of(account));
    }

    /** Free notes plus the optional details of the selected transaction type. */
    private String buildNotes(String type) {
        List<String> parts = new ArrayList<>();
        if (EXPENSE.equals(type)) {
            if (!merchantField.getText().isBlank()) parts.add("Commerçant : " + merchantField.getText().trim());
            if (paymentMethodCombo.getValue() != null) parts.add("Paiement : " + paymentMethodCombo.getValue());
            if (taxDeductibleCheck.isSelected()) parts.add("Déductible des impôts");
        } else if (INCOME.equals(type)) {
            if (incomeSourceCombo.getValue() != null) parts.add("Source : " + incomeSourceCombo.getValue());
            if (!payerField.getText().isBlank()) parts.add("Payeur : " + payerField.getText().trim());
            if (recurringIncomeCheck.isSelected()) parts.add("Revenu récurrent");
        }
        String free = notesArea.getText() == null ? "" : notesArea.getText().trim();
        if (!free.isEmpty()) parts.add(free);
        return parts.isEmpty() ? null : String.join(" · ", parts);
    }

    private boolean validateInput() {
        StringBuilder errors = new StringBuilder();
        String type = transactionTypeCombo.getValue();

        if (amountField.getText().isBlank()) {
            errors.append("• Le montant est requis\n");
        } else {
            try {
                if (UiUtils.parseAmount(amountField.getText(), BigDecimal.ZERO).signum() <= 0) {
                    errors.append("• Le montant doit être supérieur à 0\n");
                }
            } catch (NumberFormatException e) {
                errors.append("• Le montant doit être un nombre valide\n");
            }
        }
        if (!TRANSFER.equals(type) && descriptionField.getText().isBlank()) {
            errors.append("• La description est requise\n");
        }
        if (datePicker.getValue() == null) {
            errors.append("• La date est requise\n");
        } else if (datePicker.getValue().isAfter(LocalDate.now().plusYears(1))) {
            errors.append("• La date est trop éloignée dans le futur\n");
        }
        if (!TRANSFER.equals(type) && categoryCombo.getValue() == null) {
            errors.append("• La catégorie est requise\n");
        }
        if (accountCombo.getValue() == null) {
            errors.append("• Le compte est requis\n");
        }
        if (TRANSFER.equals(type) && toAccountCombo.getValue() == null) {
            errors.append("• Le compte destination est requis\n");
        }
        if (errors.length() > 0) {
            UiUtils.error("Veuillez corriger les erreurs suivantes :\n\n" + errors);
            return false;
        }
        return true;
    }

    @FXML
    private void handleCancel() {
        UiUtils.close(amountField);
    }
}
