package com.example.gestion.controllers;

import com.example.gestion.Analysis.AnalysisExporter;
import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.budgetisation.Category;
import com.example.gestion.service.AccountService;
import com.example.gestion.service.TransactionService;
import com.example.gestion.transaction.Transaction;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ViewTransactionsController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String ALL = "Tous";

    @FXML private Label titleLabel;
    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, LocalDateTime> dateColumn;
    @FXML private TableColumn<Transaction, String> descColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> accountColumn;
    @FXML private TableColumn<Transaction, String> typeColumn;
    @FXML private TableColumn<Transaction, BigDecimal> amountColumn;
    @FXML private TableColumn<Transaction, String> notesColumn;

    @FXML private TextField searchField;
    @FXML private ComboBox<Object> accountFilterCombo;
    @FXML private ComboBox<String> typeFilterCombo;
    @FXML private ComboBox<Object> categoryFilterCombo;
    @FXML private DatePicker startDateFilter;
    @FXML private DatePicker endDateFilter;
    @FXML private Label totalsLabel;

    @FXML private Button closeButton;
    @FXML private Button addTransactionButton;
    @FXML private Button deleteTransactionButton;

    private final AccountService accountService = AccountService.getInstance();
    private final TransactionService transactionService = TransactionService.getInstance();

    private final ObservableList<Transaction> allTransactions = FXCollections.observableArrayList();
    private final FilteredList<Transaction> filtered = new FilteredList<>(allTransactions);

    private User currentUser;
    /** When set, only this account's transactions are shown. */
    private Account currentAccount;
    private Map<String, Account> accountsById = Map.of();

    @FXML
    public void initialize() {
        dateColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDate()));
        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : date.format(DATE_FORMAT));
            }
        });
        descColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));
        categoryColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCategory() != null ? c.getValue().getCategory().getDisplayName() : ""));
        accountColumn.setCellValueFactory(c -> {
            Account a = accountsById.get(c.getValue().getAccountId());
            return new SimpleStringProperty(a != null ? a.getAccountName() : c.getValue().getAccountId());
        });
        typeColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType()));
        notesColumn.setCellValueFactory(c -> {
            Transaction t = c.getValue();
            String tags = t.hasTags() ? "#" + String.join(" #", t.getTags()) : "";
            String notes = t.getNotes() != null ? t.getNotes() : "";
            return new SimpleStringProperty((tags + " " + notes).trim());
        });
        amountColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getAmount()));
        amountColumn.setCellFactory(col -> new TableCell<>() {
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

        SortedList<Transaction> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(transactionTable.comparatorProperty());
        transactionTable.setItems(sorted);
        transactionTable.setPlaceholder(new Label("Aucune transaction ne correspond aux filtres"));
        dateColumn.setSortType(TableColumn.SortType.DESCENDING);
        transactionTable.getSortOrder().add(dateColumn);

        typeFilterCombo.setItems(FXCollections.observableArrayList(ALL, "Revenu", "Dépense", "Transfert"));
        typeFilterCombo.setValue(ALL);
        List<Object> categories = new ArrayList<>();
        categories.add(ALL);
        categories.addAll(List.of(Category.values()));
        categoryFilterCombo.setItems(FXCollections.observableArrayList(categories));
        categoryFilterCombo.setValue(ALL);

        // Filters apply as soon as they change
        searchField.textProperty().addListener((o, a, b) -> applyFilters());
        accountFilterCombo.valueProperty().addListener((o, a, b) -> applyFilters());
        typeFilterCombo.valueProperty().addListener((o, a, b) -> applyFilters());
        categoryFilterCombo.valueProperty().addListener((o, a, b) -> applyFilters());
        startDateFilter.valueProperty().addListener((o, a, b) -> applyFilters());
        endDateFilter.valueProperty().addListener((o, a, b) -> applyFilters());
    }

    /** Shows the transactions of every account of the user. */
    public void setUser(User user) {
        this.currentUser = user;
        this.currentAccount = null;
        titleLabel.setText("Toutes les transactions");
        reload();
    }

    /** Shows the transactions of one account. */
    public void setAccount(User user, Account account) {
        this.currentUser = user;
        this.currentAccount = account;
        titleLabel.setText("Transactions — " + account.getAccountName());
        accountFilterCombo.setDisable(true);
        reload();
    }

    private void reload() {
        if (currentUser == null) return;
        List<Account> accounts = accountService.getAllAccountsForUser(currentUser);
        accountsById = accounts.stream().collect(Collectors.toMap(Account::getAccountId, Function.identity()));

        Object selectedAccount = accountFilterCombo.getValue();
        List<Object> accountItems = new ArrayList<>();
        accountItems.add(ALL);
        accountItems.addAll(accounts);
        accountFilterCombo.setItems(FXCollections.observableArrayList(accountItems));
        accountFilterCombo.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(Object o) {
                return o instanceof Account a ? a.getAccountName() : Objects.toString(o, "");
            }

            @Override
            public Object fromString(String s) {
                return null;
            }
        });

        if (currentAccount != null) {
            Account fresh = accountsById.get(currentAccount.getAccountId());
            accountFilterCombo.setValue(fresh != null ? fresh : ALL);
            allTransactions.setAll(transactionService.getTransactionsForAccount(currentAccount.getAccountId()));
        } else {
            accountFilterCombo.setValue(selectedAccount instanceof Account a && accountsById.containsKey(a.getAccountId())
                    ? accountsById.get(a.getAccountId()) : ALL);
            allTransactions.setAll(transactionService.getTransactionsForUser(currentUser.getId()));
        }
        applyFilters();
    }

    private void applyFilters() {
        String search = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        Object accountFilter = accountFilterCombo.getValue();
        String typeFilter = typeFilterCombo.getValue();
        Object categoryFilter = categoryFilterCombo.getValue();
        LocalDate start = startDateFilter.getValue();
        LocalDate end = endDateFilter.getValue();

        filtered.setPredicate(t -> {
            if (!search.isEmpty()) {
                String haystack = String.join(" ",
                        Objects.toString(t.getDescription(), ""),
                        Objects.toString(t.getNotes(), ""),
                        t.getTagsAsString()).toLowerCase(Locale.ROOT);
                if (!haystack.contains(search)) return false;
            }
            if (accountFilter instanceof Account a && !a.getAccountId().equals(t.getAccountId())) return false;
            if (typeFilter != null && !ALL.equals(typeFilter) && !typeFilter.equals(t.getType())) return false;
            if (categoryFilter instanceof Category c && t.getCategory() != c) return false;
            LocalDate d = t.getDate().toLocalDate();
            if (start != null && d.isBefore(start)) return false;
            return end == null || !d.isAfter(end);
        });
        updateTotals();
    }

    private void updateTotals() {
        List<Transaction> visible = new ArrayList<>(filtered);
        var income = UiUtils.sumByCurrency(
                visible.stream().filter(Transaction::isEffective).filter(Transaction::isIncome).toList(),
                accountsById, Transaction::getAmount);
        var expenses = UiUtils.sumByCurrency(
                visible.stream().filter(Transaction::isEffective).filter(Transaction::isExpense).toList(),
                accountsById, t -> t.getAmount().abs());
        totalsLabel.setText(String.format("%d transaction(s)   |   Revenus : %s   |   Dépenses : %s",
                visible.size(), UiUtils.moneyByCurrency(income), UiUtils.moneyByCurrency(expenses)));
    }

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        if (currentAccount == null) accountFilterCombo.setValue(ALL);
        typeFilterCombo.setValue(ALL);
        categoryFilterCombo.setValue(ALL);
        startDateFilter.setValue(null);
        endDateFilter.setValue(null);
    }

    @FXML
    private void handleApplyFilters() {
        applyFilters();
    }

    @FXML
    private void handleDeleteTransaction() {
        Transaction selected = transactionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiUtils.warning("Veuillez sélectionner une transaction à supprimer.");
            return;
        }
        String detail = "Le solde du compte sera corrigé en conséquence. Cette action est irréversible.";
        if (selected.isTransfer()) {
            detail = "Il s'agit d'un transfert : les deux opérations (débit et crédit) seront supprimées et "
                    + "les soldes des deux comptes corrigés.";
        }
        if (!UiUtils.confirm("Supprimer « " + selected.getDescription() + " » ?", detail)) {
            return;
        }
        try {
            transactionService.deleteTransaction(selected.getTransactionId());
            reload();
        } catch (RuntimeException e) {
            UiUtils.error(e.getMessage());
        }
    }

    @FXML
    private void handleAddTransaction() {
        if (currentUser == null) {
            UiUtils.error("Aucun utilisateur connecté.");
            return;
        }
        UiUtils.openWindow("AddTransaction.fxml", "Nouvelle transaction", UiUtils.windowOf(transactionTable),
                (AddTransactionController c) -> {
                    c.setUser(currentUser);
                    if (currentAccount != null) c.preselectAccount(currentAccount.getAccountId());
                });
        reload();
    }

    @FXML
    private void handleExport() {
        List<Transaction> visible = new ArrayList<>(transactionTable.getItems());
        if (visible.isEmpty()) {
            UiUtils.warning("Aucune transaction à exporter.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter les transactions");
        chooser.setInitialFileName("transactions_" + LocalDate.now() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier CSV", "*.csv"));
        File file = chooser.showSaveDialog(UiUtils.windowOf(transactionTable));
        if (file == null) return;
        try {
            visible.sort(Comparator.comparing(Transaction::getDate));
            new AnalysisExporter().exportTransactions(visible, file.toPath());
            UiUtils.info(visible.size() + " transaction(s) exportée(s) vers\n" + file.getAbsolutePath());
        } catch (IOException e) {
            UiUtils.error("Échec de l'export : " + e.getMessage());
        }
    }

    @FXML
    private void handleClose() {
        UiUtils.close(transactionTable);
    }
}
