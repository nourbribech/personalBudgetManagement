package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.account.AccountStatus;
import com.example.gestion.account.CurrentAccount;
import com.example.gestion.account.SavingsAccount;
import com.example.gestion.service.AccountService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Currency;
import java.util.Map;
import java.util.TreeMap;

public class ViewAccountsController {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private TableView<Account> accountsTable;
    @FXML private TableColumn<Account, String> accountNameCol;
    @FXML private TableColumn<Account, String> accountTypeCol;
    @FXML private TableColumn<Account, String> currencyCol;
    @FXML private TableColumn<Account, String> balanceCol;
    @FXML private TableColumn<Account, String> availableCol;
    @FXML private TableColumn<Account, String> detailsCol;
    @FXML private TableColumn<Account, String> statusCol;
    @FXML private TableColumn<Account, String> creationDateCol;

    @FXML private CheckBox showInactiveCheck;
    @FXML private Label summaryLabel;
    @FXML private Button toggleStatusButton;

    private final AccountService accountService = AccountService.getInstance();
    private final ObservableList<Account> accountList = FXCollections.observableArrayList();
    private final FilteredList<Account> filteredAccounts = new FilteredList<>(accountList);
    private User currentUser;

    @FXML
    public void initialize() {
        setupTableColumns();
        accountsTable.setItems(filteredAccounts);
        accountsTable.setPlaceholder(new Label("Aucun compte. Cliquez sur « Ajouter un compte » pour commencer."));

        showInactiveCheck.selectedProperty().addListener((o, a, b) -> applyFilter());

        // Grey inactive accounts, double-click opens the transactions
        accountsTable.setRowFactory(tv -> {
            TableRow<Account> row = new TableRow<>() {
                @Override
                protected void updateItem(Account item, boolean empty) {
                    super.updateItem(item, empty);
                    getStyleClass().remove("row-inactive");
                    if (!empty && item != null && !item.isActive()) {
                        getStyleClass().add("row-inactive");
                    }
                }
            };
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    openTransactions(row.getItem());
                }
            });
            return row;
        });

        accountsTable.getSelectionModel().selectedItemProperty().addListener((o, old, selected) ->
                toggleStatusButton.setText(selected != null && !selected.isActive() ? "Réactiver" : "Désactiver"));

        setupContextMenu();
    }

    private void setupTableColumns() {
        accountNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAccountName()));
        accountTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType().getDisplayName()));
        currencyCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCurrency().getCurrencyCode()));
        balanceCol.setCellValueFactory(c -> new SimpleStringProperty(
                UiUtils.money(c.getValue().getBalance(), c.getValue().getCurrency())));
        availableCol.setCellValueFactory(c -> new SimpleStringProperty(
                UiUtils.money(c.getValue().getAvailableBalance(), c.getValue().getCurrency())));
        detailsCol.setCellValueFactory(c -> new SimpleStringProperty(describeConditions(c.getValue())));
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().getDisplayName()));
        creationDateCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCreationDate() != null ? c.getValue().getCreationDate().format(DATE_FORMATTER) : ""));
    }

    private static String describeConditions(Account account) {
        if (account instanceof CurrentAccount c) {
            return "Découvert " + UiUtils.money(c.getOverdraftLimit()) + " · Frais " + UiUtils.money(c.getMonthlyFee()) + "/mois";
        }
        if (account instanceof SavingsAccount s) {
            String limit = s.getWithdrawalLimit() > 0
                    ? s.getWithdrawalsThisMonth() + "/" + s.getWithdrawalLimit() + " retraits"
                    : "retraits illimités";
            return String.format("Taux %.2f %% · Min %s · %s",
                    s.getInterestRate().doubleValue() * 100, UiUtils.money(s.getMinimumBalance()), limit);
        }
        return "";
    }

    private void setupContextMenu() {
        MenuItem details = new MenuItem("Voir les détails");
        details.setOnAction(e -> withSelection(this::showAccountDetails));
        MenuItem transactions = new MenuItem("Voir les transactions");
        transactions.setOnAction(e -> withSelection(this::openTransactions));
        MenuItem edit = new MenuItem("Modifier le compte");
        edit.setOnAction(e -> handleEditAccount());
        MenuItem toggle = new MenuItem("Activer / désactiver");
        toggle.setOnAction(e -> handleToggleStatus());
        ContextMenu menu = new ContextMenu(details, transactions, edit, new SeparatorMenuItem(), toggle);
        accountsTable.setContextMenu(menu);
    }

    public void setUser(User user) {
        this.currentUser = user;
        loadAccountsForUser();
    }

    private void loadAccountsForUser() {
        if (currentUser == null) {
            UiUtils.error("Aucun utilisateur connecté.");
            return;
        }
        accountList.setAll(accountService.getAllAccountsForUser(currentUser));
        currentUser.setAccounts(accountList.stream().filter(Account::isActive).toList());
        applyFilter();
    }

    private void applyFilter() {
        boolean showInactive = showInactiveCheck.isSelected();
        filteredAccounts.setPredicate(a -> showInactive || a.isActive());
        updateSummary();
    }

    private void updateSummary() {
        Map<Currency, BigDecimal> totals = new TreeMap<>(Comparator.comparing(Currency::getCurrencyCode));
        accountList.stream().filter(Account::isActive)
                .forEach(a -> totals.merge(a.getCurrency(), a.getBalance(), BigDecimal::add));
        long active = accountList.stream().filter(Account::isActive).count();
        summaryLabel.setText(active + " compte(s) actif(s) — Total : " + UiUtils.moneyByCurrency(totals));
    }

    private void withSelection(java.util.function.Consumer<Account> action) {
        Account selected = accountsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiUtils.warning("Veuillez sélectionner un compte.");
            return;
        }
        action.accept(selected);
    }

    private void showAccountDetails(Account account) {
        StringBuilder sb = new StringBuilder();
        sb.append("Type : ").append(account.getType().getDisplayName()).append('\n');
        sb.append("Devise : ").append(account.getCurrency().getCurrencyCode()).append('\n');
        sb.append("Solde : ").append(UiUtils.money(account.getBalance(), account.getCurrency())).append('\n');
        sb.append("Disponible : ").append(UiUtils.money(account.getAvailableBalance(), account.getCurrency())).append('\n');
        sb.append("Statut : ").append(account.getStatus().getDisplayName()).append('\n');
        sb.append("Créé le : ").append(account.getCreationDate().format(DATE_FORMATTER)).append('\n');
        sb.append("Transactions : ").append(account.getTransactions().size()).append('\n');
        sb.append(describeConditions(account));
        if (account instanceof SavingsAccount s) {
            sb.append("\nIntérêts annuels estimés : ")
                    .append(UiUtils.money(s.getProjectedAnnualInterest(), s.getCurrency()));
        }
        UiUtils.info(account.getAccountName() + "\n\n" + sb);
    }

    private void openTransactions(Account account) {
        UiUtils.openWindow("ViewTransactions.fxml", "Transactions — " + account.getAccountName(),
                UiUtils.windowOf(accountsTable), (ViewTransactionsController c) -> c.setAccount(currentUser, account));
        loadAccountsForUser();
    }

    @FXML
    private void handleViewTransactions() {
        withSelection(this::openTransactions);
    }

    @FXML
    private void handleAddAccount() {
        if (currentUser == null) {
            UiUtils.error("Aucun utilisateur connecté.");
            return;
        }
        UiUtils.openWindow("AddAccount.fxml", "Ajouter un compte", UiUtils.windowOf(accountsTable),
                (AddAccountController c) -> c.setUser(currentUser));
        loadAccountsForUser();
    }

    @FXML
    private void handleEditAccount() {
        withSelection(account -> {
            UiUtils.openWindow("AddAccount.fxml", "Modifier le compte", UiUtils.windowOf(accountsTable),
                    (AddAccountController c) -> {
                        c.setUser(currentUser);
                        c.setAccount(account);
                    });
            loadAccountsForUser();
        });
    }

    @FXML
    private void handleToggleStatus() {
        withSelection(account -> {
            boolean activate = !account.isActive();
            String action = activate ? "réactiver" : "désactiver";
            String detail = activate ? "Le compte pourra de nouveau recevoir des transactions."
                    : "Aucune transaction ne pourra être ajoutée sur ce compte tant qu'il est inactif.";
            if (!UiUtils.confirm("Voulez-vous " + action + " « " + account.getAccountName() + " » ?", detail)) {
                return;
            }
            account.setStatus(activate ? AccountStatus.ACTIVE : AccountStatus.INACTIVE);
            try {
                accountService.updateAccountStatus(account);
            } catch (RuntimeException e) {
                UiUtils.error(e.getMessage());
            }
            loadAccountsForUser();
        });
    }

    @FXML
    private void handleDeleteAccount() {
        withSelection(account -> {
            int count = account.getTransactions().size();
            if (!UiUtils.confirm("Supprimer définitivement « " + account.getAccountName() + " » ?",
                    "Le compte et ses " + count + " transaction(s) seront supprimés. Cette action est irréversible."
                            + "\nAstuce : vous pouvez plutôt le désactiver pour conserver l'historique.")) {
                return;
            }
            try {
                accountService.deleteAccount(account.getAccountId(), currentUser);
            } catch (RuntimeException e) {
                UiUtils.error(e.getMessage());
            }
            loadAccountsForUser();
        });
    }

    @FXML
    private void handleClose() {
        UiUtils.close(accountsTable);
    }
}
