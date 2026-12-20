package com.example.gestion.controllers;

import com.example.gestion.User.User;
import com.example.gestion.budgetisation.Budget;
import com.example.gestion.budgetisation.BudgetStatus;
import com.example.gestion.service.BudgetService;
import com.example.gestion.service.TransactionService;
import com.example.gestion.transaction.Transaction;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ViewBudgetsController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private TableView<Budget> budgetsTable;
    @FXML private TableColumn<Budget, String> budgetNameCol;
    @FXML private TableColumn<Budget, String> periodCol;
    @FXML private TableColumn<Budget, String> startDateCol;
    @FXML private TableColumn<Budget, String> endDateCol;
    @FXML private TableColumn<Budget, String> limitCol;
    @FXML private TableColumn<Budget, String> spentCol;
    @FXML private TableColumn<Budget, String> remainingCol;
    @FXML private TableColumn<Budget, Budget> progressCol;
    @FXML private TableColumn<Budget, String> statusCol;
    @FXML private CheckBox showArchivedCheck;
    @FXML private Button archiveButton;

    private final BudgetService budgetService = BudgetService.getInstance();
    private User currentUser;
    private final Map<String, BigDecimal> spentByBudget = new HashMap<>();

    @FXML
    public void initialize() {
        budgetNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        periodCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPeriod().getDisplayName()));
        startDateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStartDate().format(DATE_FORMAT)));
        endDateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEndDate().format(DATE_FORMAT)));
        limitCol.setCellValueFactory(c -> new SimpleStringProperty(UiUtils.money(c.getValue().getSpendingLimit())));
        spentCol.setCellValueFactory(c -> new SimpleStringProperty(UiUtils.money(spent(c.getValue()))));
        remainingCol.setCellValueFactory(c -> new SimpleStringProperty(
                UiUtils.money(c.getValue().getSpendingLimit().subtract(spent(c.getValue())))));
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().getDisplayName()));

        progressCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        progressCol.setCellFactory(col -> new TableCell<>() {
            private final ProgressBar bar = new ProgressBar();
            private final Label pct = new Label();
            private final HBox box = new HBox(6, bar, pct);

            {
                bar.setPrefWidth(90);
            }

            @Override
            protected void updateItem(Budget budget, boolean empty) {
                super.updateItem(budget, empty);
                if (empty || budget == null) {
                    setGraphic(null);
                    return;
                }
                BigDecimal limit = budget.getSpendingLimit();
                BigDecimal spent = spent(budget);
                double ratio = limit.signum() == 0 ? (spent.signum() > 0 ? 1 : 0) : spent.doubleValue() / limit.doubleValue();
                bar.setProgress(Math.min(1, ratio));
                bar.getStyleClass().removeAll("warning", "over");
                if (ratio > 1) {
                    bar.getStyleClass().add("over");
                } else if (budget.getRules().isAlertReached(spent, limit)) {
                    bar.getStyleClass().add("warning");
                }
                pct.setText(String.format("%.0f %%", ratio * 100));
                setGraphic(box);
            }
        });

        budgetsTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Budget item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("row-inactive");
                if (!empty && item != null && !item.isActive()) getStyleClass().add("row-inactive");
            }
        });
        budgetsTable.setPlaceholder(new Label("Aucun budget. Cliquez sur « Ajouter un budget » pour commencer."));
        budgetsTable.getSelectionModel().selectedItemProperty().addListener((o, a, b) ->
                archiveButton.setText(b != null && !b.isActive() ? "Réactiver" : "Archiver"));
        showArchivedCheck.selectedProperty().addListener((o, a, b) -> reload());
    }

    public void setUser(User user) {
        this.currentUser = user;
        reload();
    }

    private BigDecimal spent(Budget b) {
        return spentByBudget.getOrDefault(b.getBudgetId(), BigDecimal.ZERO);
    }

    private void reload() {
        if (currentUser == null) return;
        List<Transaction> transactions = TransactionService.getInstance().getTransactionsForUser(currentUser.getId());
        List<Budget> budgets = budgetService.getBudgetsForUser(currentUser).stream()
                .filter(b -> showArchivedCheck.isSelected() || b.isActive())
                .toList();
        spentByBudget.clear();
        budgets.forEach(b -> spentByBudget.put(b.getBudgetId(), budgetService.computeSpent(b, transactions)));
        budgetsTable.setItems(FXCollections.observableArrayList(budgets));
    }

    private Budget selected() {
        Budget b = budgetsTable.getSelectionModel().getSelectedItem();
        if (b == null) UiUtils.warning("Veuillez sélectionner un budget.");
        return b;
    }

    @FXML
    private void handleAddBudget() {
        UiUtils.openWindow("AddBudget.fxml", "Nouveau budget", UiUtils.windowOf(budgetsTable),
                (AddBudgetController c) -> c.setUser(currentUser));
        reload();
    }

    @FXML
    private void handleArchive() {
        Budget b = selected();
        if (b == null) return;
        BudgetStatus newStatus = b.isActive() ? BudgetStatus.ARCHIVED : BudgetStatus.ACTIVE;
        try {
            budgetService.updateStatus(b, newStatus);
        } catch (RuntimeException e) {
            UiUtils.error(e.getMessage());
        }
        reload();
    }

    @FXML
    private void handleDelete() {
        Budget b = selected();
        if (b == null) return;
        if (!UiUtils.confirm("Supprimer le budget « " + b.getName() + " » ?",
                "Les transactions ne sont pas supprimées. Cette action est irréversible.")) {
            return;
        }
        try {
            budgetService.deleteBudget(b);
        } catch (RuntimeException e) {
            UiUtils.error(e.getMessage());
        }
        reload();
    }

    @FXML
    private void handleClose() {
        UiUtils.close(budgetsTable);
    }
}
