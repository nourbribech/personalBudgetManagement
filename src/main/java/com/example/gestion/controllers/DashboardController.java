package com.example.gestion.controllers;

import com.example.gestion.Analysis.AnalysisResult;
import com.example.gestion.Analysis.BasicFinancialAnalyzer;
import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.budgetisation.Budget;
import com.example.gestion.service.AccountService;
import com.example.gestion.service.BudgetService;
import com.example.gestion.service.UserService;
import com.example.gestion.transaction.Transaction;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public class DashboardController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private Label welcomeLabel;
    @FXML private Button usersBtn;
    @FXML private Label balanceLabel;
    @FXML private Label accountsCountLabel;
    @FXML private Label totalIncomeLabel;
    @FXML private Label totalExpensesLabel;
    @FXML private Label netLabel;
    @FXML private BarChart<String, Number> expensesChart;
    @FXML private ListView<BudgetLine> budgetAlertsList;
    @FXML private TableView<Transaction> recentTable;
    @FXML private TableColumn<Transaction, String> recentDateCol;
    @FXML private TableColumn<Transaction, String> recentDescCol;
    @FXML private TableColumn<Transaction, String> recentCategoryCol;
    @FXML private TableColumn<Transaction, String> recentAccountCol;
    @FXML private TableColumn<Transaction, BigDecimal> recentAmountCol;

    private final AccountService accountService = AccountService.getInstance();
    private final BudgetService budgetService = BudgetService.getInstance();

    private User currentUser;
    private Map<String, Account> accountsById = Map.of();

    /** One line of the budget list: name, consumption and whether it needs attention. */
    record BudgetLine(Budget budget, BigDecimal spent) {
        double ratio() {
            BigDecimal limit = budget.getSpendingLimit();
            return limit.signum() == 0 ? (spent.signum() > 0 ? 1.5 : 0) : spent.doubleValue() / limit.doubleValue();
        }
    }

    @FXML
    public void initialize() {
        recentTable.setPlaceholder(new Label("Aucune transaction pour le moment"));
        budgetAlertsList.setPlaceholder(new Label("Aucun budget actif"));

        recentDateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDate().format(DATE_FORMAT)));
        recentDescCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));
        recentCategoryCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isTransfer() ? "Transfert" : String.valueOf(c.getValue().getCategory())));
        recentAccountCol.setCellValueFactory(c -> {
            Account a = accountsById.get(c.getValue().getAccountId());
            return new SimpleStringProperty(a != null ? a.getAccountName() : c.getValue().getAccountId());
        });
        recentAmountCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getAmount()));
        recentAmountCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);
                getStyleClass().removeAll("positive", "negative");
                if (empty || amount == null) {
                    setText(null);
                    return;
                }
                Transaction t = getTableRow() != null ? getTableRow().getItem() : null;
                Account a = t != null ? accountsById.get(t.getAccountId()) : null;
                setText(UiUtils.signedMoney(amount) + (a != null ? " " + a.getCurrency().getCurrencyCode() : ""));
                getStyleClass().add(amount.signum() < 0 ? "negative" : "positive");
            }
        });

        budgetAlertsList.setCellFactory(list -> new ListCell<>() {
            {
                // wrap long lines inside the list width instead of scrolling horizontally
                setWrapText(true);
                setPrefWidth(0);
            }

            @Override
            protected void updateItem(BudgetLine line, boolean empty) {
                super.updateItem(line, empty);
                getStyleClass().removeAll("positive", "negative");
                if (empty || line == null) {
                    setText(null);
                    return;
                }
                Budget b = line.budget();
                String state;
                if (line.ratio() > 1) {
                    state = "⚠ Dépassé";
                    getStyleClass().add("negative");
                } else if (b.getRules().isAlertReached(line.spent(), b.getSpendingLimit())) {
                    state = "⚠ Seuil d'alerte atteint";
                    getStyleClass().add("negative");
                } else {
                    state = "✓ Dans les limites";
                    getStyleClass().add("positive");
                }
                setText(String.format("%s%n%s / %s (%.0f %%)  —  %s",
                        b.getName(), UiUtils.money(line.spent()), UiUtils.money(b.getSpendingLimit()),
                        line.ratio() * 100, state));
            }
        });
    }

    public void setUser(User user) {
        this.currentUser = user;
        welcomeLabel.setText("Bienvenue, " + user.getUsername() + " (" + user.getRole().getDisplayName() + ")");
        usersBtn.setVisible(user.isAdmin());
        usersBtn.setManaged(user.isAdmin());
        refresh();
    }

    /** Reloads accounts, transactions and budgets from the database and updates every widget. */
    public void refresh() {
        if (currentUser == null) return;

        List<Account> allAccounts = accountService.getAllAccountsForUser(currentUser);
        List<Account> activeAccounts = allAccounts.stream().filter(Account::isActive).toList();
        currentUser.setAccounts(activeAccounts);
        currentUser.setBudgets(budgetService.getBudgetsForUser(currentUser));
        accountsById = allAccounts.stream().collect(Collectors.toMap(Account::getAccountId, Function.identity()));

        List<Transaction> allTransactions = allAccounts.stream()
                .flatMap(a -> a.getTransactions().stream())
                .sorted(Comparator.comparing(Transaction::getDate).reversed())
                .collect(Collectors.toList());

        // Total balance per currency
        Map<Currency, BigDecimal> balances = new TreeMap<>(Comparator.comparing(Currency::getCurrencyCode));
        activeAccounts.forEach(a -> balances.merge(a.getCurrency(), a.getBalance(), BigDecimal::add));
        balanceLabel.setText(UiUtils.moneyByCurrency(balances));
        accountsCountLabel.setText(activeAccounts.size() + " compte(s) actif(s)");

        // Current month figures
        YearMonth thisMonth = YearMonth.now();
        List<Transaction> monthTx = allTransactions.stream()
                .filter(Transaction::isEffective)
                .filter(t -> YearMonth.from(t.getDate()).equals(thisMonth))
                .toList();
        Map<Currency, BigDecimal> income = UiUtils.sumByCurrency(
                monthTx.stream().filter(Transaction::isIncome).toList(), accountsById, Transaction::getAmount);
        Map<Currency, BigDecimal> expenses = UiUtils.sumByCurrency(
                monthTx.stream().filter(Transaction::isExpense).toList(), accountsById, t -> t.getAmount().abs());
        Map<Currency, BigDecimal> net = new TreeMap<>(Comparator.comparing(Currency::getCurrencyCode));
        income.forEach((c, v) -> net.merge(c, v, BigDecimal::add));
        expenses.forEach((c, v) -> net.merge(c, v.negate(), BigDecimal::add));

        totalIncomeLabel.setText(UiUtils.moneyByCurrency(income));
        totalExpensesLabel.setText(UiUtils.moneyByCurrency(expenses));
        netLabel.setText(UiUtils.moneyByCurrency(net));
        netLabel.getStyleClass().removeAll("positive", "negative");
        BigDecimal netSum = net.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (netSum.signum() != 0) netLabel.getStyleClass().add(netSum.signum() > 0 ? "positive" : "negative");

        // Expenses by category for the current month
        AnalysisResult monthAnalysis = new BasicFinancialAnalyzer().analyze(currentUser, new ArrayList<>(monthTx));
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        monthAnalysis.getSpendingByCategory()
                .forEach((category, amount) -> series.getData().add(new XYChart.Data<>(category, amount.doubleValue())));
        expensesChart.getData().clear();
        expensesChart.getData().add(series);

        // Budgets
        budgetAlertsList.setItems(FXCollections.observableArrayList(
                currentUser.getBudgets().stream()
                        .filter(Budget::isActive)
                        .map(b -> new BudgetLine(b, budgetService.computeSpent(b, allTransactions)))
                        .sorted(Comparator.comparingDouble(BudgetLine::ratio).reversed())
                        .toList()));

        recentTable.setItems(FXCollections.observableArrayList(
                allTransactions.stream().limit(10).toList()));
    }

    // ------------------------------------------------------------------ navigation

    @FXML
    private void handleAccounts() {
        UiUtils.openWindow("ViewAccounts.fxml", "Mes comptes", UiUtils.windowOf(recentTable),
                (ViewAccountsController c) -> c.setUser(currentUser));
        refresh();
    }

    @FXML
    private void handleTransactions() {
        UiUtils.openWindow("ViewTransactions.fxml", "Historique des transactions", UiUtils.windowOf(recentTable),
                (ViewTransactionsController c) -> c.setUser(currentUser));
        refresh();
    }

    @FXML
    private void handleAddTransaction() {
        UiUtils.openWindow("AddTransaction.fxml", "Nouvelle transaction", UiUtils.windowOf(recentTable),
                (AddTransactionController c) -> c.setUser(currentUser));
        refresh();
    }

    @FXML
    private void handleBudgets() {
        UiUtils.openWindow("ViewBudgets.fxml", "Mes budgets", UiUtils.windowOf(recentTable),
                (ViewBudgetsController c) -> c.setUser(currentUser));
        refresh();
    }

    @FXML
    private void handleReports() {
        UiUtils.openWindow("ViewReports.fxml", "Rapports financiers", UiUtils.windowOf(recentTable),
                (ViewReportsController c) -> c.setUser(currentUser));
    }

    @FXML
    private void handleUsers() {
        if (currentUser == null || !currentUser.isAdmin()) return;
        UiUtils.openWindow("ManageUsers.fxml", "Gestion des utilisateurs", UiUtils.windowOf(recentTable),
                (ManageUsersController c) -> c.setCurrentUser(currentUser));
    }

    @FXML
    private void handleRefresh() {
        refresh();
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        if (!UiUtils.confirm("Déconnexion", "Voulez-vous vous déconnecter ?")) return;
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/gestion/Login.fxml"));
            Scene scene = new Scene(loader.load());
            UiUtils.applyStyles(scene);
            Stage login = new Stage();
            login.setTitle("Gestion — Connexion");
            login.setScene(scene);
            login.setResizable(false);
            login.show();
            UiUtils.close(recentTable);
        } catch (Exception e) {
            UiUtils.error("Impossible de revenir à l'écran de connexion : " + e.getMessage());
        }
    }

    @FXML
    private void handleChangePassword() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Changer le mot de passe");
        dialog.setHeaderText("Utilisateur : " + currentUser.getUsername());
        dialog.initOwner(UiUtils.windowOf(recentTable));
        UiUtils.styleDialog(dialog);
        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        PasswordField oldPwd = new PasswordField();
        PasswordField newPwd = new PasswordField();
        PasswordField confirmPwd = new PasswordField();
        Label error = new Label();
        error.getStyleClass().add("error-label");
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 10, 0, 10));
        grid.addRow(0, new Label("Ancien mot de passe"), oldPwd);
        grid.addRow(1, new Label("Nouveau mot de passe"), newPwd);
        grid.addRow(2, new Label("Confirmation"), confirmPwd);
        grid.add(error, 0, 3, 2, 1);
        dialog.getDialogPane().setContent(grid);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(save);
        saveButton.addEventFilter(ActionEvent.ACTION, e -> {
            if (!newPwd.getText().equals(confirmPwd.getText())) {
                error.setText("Les mots de passe ne correspondent pas.");
                e.consume();
                return;
            }
            try {
                UserService.changePassword(currentUser, oldPwd.getText(), newPwd.getText());
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage());
                e.consume();
            }
        });

        dialog.showAndWait().filter(b -> b == save)
                .ifPresent(b -> UiUtils.info("Mot de passe modifié avec succès."));
    }
}
