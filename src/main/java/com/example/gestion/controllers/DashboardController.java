package com.example.gestion.controllers;

import com.example.gestion.Analysis.AnalysisResult;
import com.example.gestion.Analysis.BasicFinancialAnalyzer;
import com.example.gestion.User.User;
import com.example.gestion.service.TransactionService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Collections;

public class DashboardController {

    @FXML private Label totalIncomeLabel;
    @FXML private Label totalExpensesLabel;
    @FXML private Label balanceLabel;
    @FXML private BarChart<String, Number> expensesChart;

    @FXML private Button transactionsBtn; // Injected from FXML

    private User currentUser;
    private AnalysisResult currentAnalysis;

    @FXML
    public void initialize() {
        // Optional: set a click listener if not using FXML onAction
        if (transactionsBtn != null) {
            transactionsBtn.setOnAction(e -> openTransactions());
        }
    }

    public void setUser(User user) {
        this.currentUser = user;

        // Run analysis for this user
        BasicFinancialAnalyzer analyzer = new BasicFinancialAnalyzer(
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList()
        );

        this.currentAnalysis = analyzer.analyze(user);

        // Update dashboard UI
        updateDashboard();
    }

    private void updateDashboard() {
        if (currentAnalysis == null) return;

        totalIncomeLabel.setText("TND" + currentAnalysis.getTotalIncome());
        totalExpensesLabel.setText("TND" + currentAnalysis.getTotalExpense());
        balanceLabel.setText("TND" + currentAnalysis.getNetBalance());

        if (expensesChart != null) {
            expensesChart.getData().clear();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            currentAnalysis.getSpendingByCategory().forEach((category, amount) -> {
                series.getData().add(new XYChart.Data<>(category, amount));
            });
            expensesChart.getData().add(series);
        }
    }

    @FXML
    private void handleTransactions() {
        openTransactions();
    }

    private void openTransactions() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/gestion/ViewTransactions.fxml"));
            Scene scene = new Scene(loader.load());
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Historique des Transactions");

            // Pass current user to transactions controller
            ViewTransactionsController controller = loader.getController();
            controller.setUser(currentUser);

            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
    @FXML
    private void handleAccounts() {
        openAccounts();
    }


    @FXML
    private void openAccounts() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/gestion/ViewAccounts.fxml"));
            Scene scene = new Scene(loader.load());
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Mes Comptes");

            // Pass current user
            ViewAccountsController controller = loader.getController();
            controller.setUser(currentUser);

            stage.show();

        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }


    @FXML
    private Button budgetsBtn; // optional if using onAction

    @FXML
    private void handleBudgets() {
        openBudgets();
    }

    private void openBudgets() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/gestion/ViewBudgets.fxml"));
            Scene scene = new Scene(loader.load());
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Mes Budgets");
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
    @FXML private Button reportsBtn;

    @FXML
    private void handleReports() {
        openReports();
    }

    private void openReports() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/gestion/ViewReports.fxml"));
            Scene scene = new Scene(loader.load());
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Financial Reports");

            // Pass current user to reports controller
            ViewReportsController controller = loader.getController();
            controller.setUser(currentUser);

            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }


//TODO add button to view trannsactions to add a transaction


}
