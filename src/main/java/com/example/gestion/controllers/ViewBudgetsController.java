package com.example.gestion.controllers;

import com.example.gestion.budgetisation.Budget;
import com.example.gestion.service.BudgetService;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.collections.FXCollections;
import java.time.format.DateTimeFormatter;

public class ViewBudgetsController {

    @FXML
    private TableView<Budget> budgetsTable;

    @FXML
    private TableColumn<Budget, String> budgetNameCol;

    @FXML
    private TableColumn<Budget, String> totalIncomeCol;

    @FXML
    private TableColumn<Budget, String> savingsTargetCol;

    @FXML
    private TableColumn<Budget, String> periodCol;

    @FXML
    private TableColumn<Budget, String> statusCol;

    @FXML
    private TableColumn<Budget, String> startDateCol;

    @FXML
    private TableColumn<Budget, String> endDateCol;

    private final BudgetService budgetService = BudgetService.getInstance();

    @FXML
    private void handleClose() {
        // Close the current window
        budgetsTable.getScene().getWindow().hide();
    }

    @FXML
    private void handleAddBudget() {
        // Placeholder for opening the add-budget dialog
        System.out.println("Add Budget button clicked!");
    }

    @FXML
    public void initialize() {

        // Bind columns to Budget getters
        budgetNameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        totalIncomeCol.setCellValueFactory(new PropertyValueFactory<>("totalIncome"));
        savingsTargetCol.setCellValueFactory(new PropertyValueFactory<>("savingsTarget"));
        periodCol.setCellValueFactory(new PropertyValueFactory<>("period"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));

        // For date columns we convert LocalDate to String
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        startDateCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getStartDate() != null ?
                                cellData.getValue().getStartDate().format(formatter) : ""
                ));

        endDateCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getEndDate() != null ?
                                cellData.getValue().getEndDate().format(formatter) : ""
                ));

        // Load budgets into table
        budgetsTable.setItems(FXCollections.observableArrayList(budgetService.getBudgets()));
    }
}
