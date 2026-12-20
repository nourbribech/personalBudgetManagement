package com.example.gestion.controllers;

import com.example.gestion.Analysis.AnalysisExporter;
import com.example.gestion.Analysis.AnalysisResult;
import com.example.gestion.Analysis.BasicFinancialAnalyzer;
import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.service.AccountService;
import com.example.gestion.transaction.Transaction;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class ViewReportsController {

    private enum Period {
        THIS_MONTH("Mois en cours"),
        LAST_3_MONTHS("3 derniers mois"),
        LAST_12_MONTHS("12 derniers mois"),
        THIS_YEAR("Année en cours"),
        ALL("Toute la période");

        private final String label;

        Period(String label) { this.label = label; }

        LocalDate start() {
            LocalDate today = LocalDate.now();
            return switch (this) {
                case THIS_MONTH -> today.withDayOfMonth(1);
                case LAST_3_MONTHS -> today.withDayOfMonth(1).minusMonths(2);
                case LAST_12_MONTHS -> today.withDayOfMonth(1).minusMonths(11);
                case THIS_YEAR -> today.withDayOfYear(1);
                case ALL -> LocalDate.MIN;
            };
        }

        @Override
        public String toString() { return label; }
    }

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRENCH);

    @FXML private ComboBox<Period> periodCombo;
    @FXML private Label totalIncomeLabel;
    @FXML private Label totalExpensesLabel;
    @FXML private Label balanceLabel;
    @FXML private Label savingsRateLabel;
    @FXML private Label currencyHint;
    @FXML private PieChart categoryPieChart;
    @FXML private TableView<Map.Entry<String, BigDecimal>> categoryTable;
    @FXML private TableColumn<Map.Entry<String, BigDecimal>, String> categoryNameCol;
    @FXML private TableColumn<Map.Entry<String, BigDecimal>, String> categoryAmountCol;
    @FXML private TableColumn<Map.Entry<String, BigDecimal>, String> categoryShareCol;
    @FXML private BarChart<String, Number> monthlyChart;
    @FXML private Button exportButton;

    private User currentUser;
    private List<Transaction> allTransactions = List.of();
    private List<Transaction> periodTransactions = List.of();
    private AnalysisResult analysis;

    @FXML
    public void initialize() {
        periodCombo.getItems().addAll(Period.values());
        periodCombo.setValue(Period.LAST_12_MONTHS);
        periodCombo.valueProperty().addListener((o, a, b) -> loadReports());

        categoryNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getKey()));
        categoryAmountCol.setCellValueFactory(c -> new SimpleStringProperty(UiUtils.money(c.getValue().getValue())));
        categoryShareCol.setCellValueFactory(c -> {
            BigDecimal total = analysis != null ? analysis.getTotalExpense() : BigDecimal.ZERO;
            double share = total.signum() == 0 ? 0 : c.getValue().getValue().doubleValue() / total.doubleValue() * 100;
            return new SimpleStringProperty(String.format("%.1f %%", share));
        });
        categoryTable.setPlaceholder(new Label("Aucune dépense"));
        categoryPieChart.setTitle(null);
    }

    public void setUser(User user) {
        this.currentUser = user;
        List<Account> accounts = AccountService.getInstance().getAllAccountsForUser(user);
        allTransactions = accounts.stream().flatMap(a -> a.getTransactions().stream()).toList();
        long currencies = accounts.stream().map(Account::getCurrency).distinct().count();
        currencyHint.setText(currencies > 1
                ? "Attention : vos comptes utilisent plusieurs devises, les montants sont additionnés sans conversion."
                : accounts.isEmpty() ? "" : "Montants en " + accounts.get(0).getCurrency().getCurrencyCode());
        loadReports();
    }

    private void loadReports() {
        if (currentUser == null) return;
        LocalDate start = periodCombo.getValue().start();
        periodTransactions = allTransactions.stream()
                .filter(t -> !t.getDate().toLocalDate().isBefore(start))
                .filter(t -> !t.getDate().toLocalDate().isAfter(LocalDate.now()))
                .sorted(Comparator.comparing(Transaction::getDate))
                .toList();

        analysis = new BasicFinancialAnalyzer().analyze(currentUser, new ArrayList<>(periodTransactions));

        totalIncomeLabel.setText(UiUtils.money(analysis.getTotalIncome()));
        totalExpensesLabel.setText(UiUtils.money(analysis.getTotalExpense()));
        balanceLabel.setText(UiUtils.signedMoney(analysis.getNetBalance()));
        balanceLabel.getStyleClass().removeAll("positive", "negative");
        if (analysis.getNetBalance().signum() != 0) {
            balanceLabel.getStyleClass().add(analysis.getNetBalance().signum() > 0 ? "positive" : "negative");
        }
        savingsRateLabel.setText(analysis.getTotalIncome().signum() == 0 ? "—"
                : String.format("%.1f %%", analysis.getNetBalance().doubleValue() / analysis.getTotalIncome().doubleValue() * 100));

        categoryPieChart.setData(FXCollections.observableArrayList(
                analysis.getSpendingByCategory().entrySet().stream()
                        .map(e -> new PieChart.Data(e.getKey(), e.getValue().doubleValue()))
                        .collect(Collectors.toList())));
        categoryTable.setItems(FXCollections.observableArrayList(
                new ArrayList<>(analysis.getSpendingByCategory().entrySet())));

        // Monthly income vs expenses
        Map<YearMonth, BigDecimal[]> byMonth = new TreeMap<>();
        for (Transaction t : periodTransactions) {
            if (!t.isEffective() || t.isTransfer()) continue;
            BigDecimal[] values = byMonth.computeIfAbsent(YearMonth.from(t.getDate()),
                    m -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            if (t.isIncome()) values[0] = values[0].add(t.getAmount());
            else if (t.isExpense()) values[1] = values[1].add(t.getAmount().abs());
        }
        XYChart.Series<String, Number> income = new XYChart.Series<>();
        income.setName("Revenus");
        XYChart.Series<String, Number> expenses = new XYChart.Series<>();
        expenses.setName("Dépenses");
        byMonth.forEach((month, v) -> {
            String label = month.format(MONTH_FORMAT);
            income.getData().add(new XYChart.Data<>(label, v[0].doubleValue()));
            expenses.getData().add(new XYChart.Data<>(label, v[1].doubleValue()));
        });
        monthlyChart.getData().clear();
        monthlyChart.getData().add(income);
        monthlyChart.getData().add(expenses);
    }

    @FXML
    private void handleExport() {
        if (analysis == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter le rapport");
        chooser.setInitialFileName("rapport_" + LocalDate.now() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier CSV", "*.csv"));
        File file = chooser.showSaveDialog(UiUtils.windowOf(exportButton));
        if (file == null) return;
        try {
            new AnalysisExporter().export(analysis, periodTransactions, file.toPath());
            UiUtils.info("Rapport exporté vers\n" + file.getAbsolutePath());
        } catch (IOException e) {
            UiUtils.error("Échec de l'export : " + e.getMessage());
        }
    }

    @FXML
    private void handleClose() {
        UiUtils.close(totalIncomeLabel);
    }
}
