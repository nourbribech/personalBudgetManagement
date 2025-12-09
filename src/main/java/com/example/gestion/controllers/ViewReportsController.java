package com.example.gestion.controllers;

import com.example.gestion.Analysis.AnalysisResult;
import com.example.gestion.Analysis.BasicFinancialAnalyzer;
import com.example.gestion.User.User;
import com.example.gestion.transaction.Transaction;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

public class ViewReportsController {

    @FXML
    private Label totalIncomeLabel;

    @FXML
    private Label totalExpensesLabel;

    @FXML
    private Label balanceLabel;

    @FXML
    private PieChart categoryPieChart;

    @FXML
    private LineChart<String, Number> monthlyLineChart;

    private User currentUser;

    public void setUser(User user) {
        this.currentUser = user;
        loadReports();
    }

    private void loadReports() {
        if (currentUser == null) return;

        BasicFinancialAnalyzer analyzer = new BasicFinancialAnalyzer(
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList()
        );

        AnalysisResult analysis = analyzer.analyze(currentUser);

        // Set totals
        totalIncomeLabel.setText("TND " + analysis.getTotalIncome());
        totalExpensesLabel.setText("TND " + analysis.getTotalExpense());
        balanceLabel.setText("TND " + analysis.getNetBalance());

        // PieChart: Spending by category
        categoryPieChart.setData(FXCollections.observableArrayList(
                analysis.getSpendingByCategory().entrySet().stream()
                        .map(e -> new PieChart.Data(e.getKey(), e.getValue().doubleValue()))
                        .collect(Collectors.toList())
        ));

        // LineChart: Monthly trends
        Map<YearMonth, BigDecimal> monthlyExpenses = currentUser.getAccounts().stream()
                .flatMap(acc -> acc.getTransactions().stream())
                .filter(tx -> tx.getAmount().compareTo(BigDecimal.ZERO) < 0)
                .collect(Collectors.groupingBy(
                        tx -> YearMonth.from(tx.getDate().toLocalDate()),
                        TreeMap::new,
                        Collectors.mapping(Transaction::getAmount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))
                ));

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Monthly Expenses");

        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy");
        monthlyExpenses.forEach((month, amount) ->
                series.getData().add(new XYChart.Data<>(month.format(monthFormatter), amount.doubleValue()))
        );

        monthlyLineChart.getData().clear();
        monthlyLineChart.getData().add(series);
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) totalIncomeLabel.getScene().getWindow();
        stage.close();
    }
}
