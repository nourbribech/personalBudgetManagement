package com.example.gestion.service;

import com.example.gestion.Database;
import com.example.gestion.User.User;
import com.example.gestion.budgetisation.Budget;
import com.example.gestion.budgetisation.BudgetPeriod;
import com.example.gestion.budgetisation.BudgetRules;
import com.example.gestion.budgetisation.BudgetStatus;
import com.example.gestion.transaction.Transaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class BudgetService {

    private static final BudgetService INSTANCE = new BudgetService();

    public static BudgetService getInstance() { return INSTANCE; }

    private BudgetService() {}

    public void addBudget(Budget budget) {
        String sql = """
            INSERT INTO budgets (
                id, user_id, name, description, period, start_date, end_date,
                total_income, savings_target, status, linked_accounts,
                allow_over_budget, auto_adjust_categories, rollover_surplus,
                alert_threshold, grace_period_days
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, budget.getBudgetId());
            stmt.setInt(2, budget.getUserId());
            stmt.setString(3, budget.getName());
            stmt.setString(4, budget.getDescription());
            stmt.setString(5, budget.getPeriod().name());
            stmt.setString(6, budget.getStartDate().toString());
            stmt.setString(7, budget.getEndDate().toString());
            stmt.setBigDecimal(8, budget.getTotalIncome());
            stmt.setBigDecimal(9, budget.getSavingsTarget());
            stmt.setString(10, budget.getStatus().name());
            stmt.setString(11, String.join(",", budget.getLinkedAccountIds()));

            BudgetRules rules = budget.getRules();
            stmt.setInt(12, rules.allowOverBudget() ? 1 : 0);
            stmt.setInt(13, rules.autoAdjustCategories() ? 1 : 0);
            stmt.setInt(14, rules.rolloverSurplus() ? 1 : 0);
            stmt.setDouble(15, rules.alertThreshold());
            stmt.setInt(16, rules.gracePeriodDays());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Échec de la création du budget : " + e.getMessage(), e);
        }
    }

    /** Budgets of the user (budgets created before budgets were per-user are shown to everyone). */
    public List<Budget> getBudgetsForUser(User user) {
        List<Budget> list = new ArrayList<>();
        String sql = "SELECT * FROM budgets WHERE user_id = ? OR user_id IS NULL OR user_id = 0 ORDER BY start_date DESC";
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, user.getId());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Budget b = mapBudget(rs);
                    if (b != null) list.add(b);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading budgets: " + e.getMessage());
        }
        return list;
    }

    public void updateStatus(Budget budget, BudgetStatus status) {
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement("UPDATE budgets SET status = ? WHERE id = ?")) {
            stmt.setString(1, status.name());
            stmt.setString(2, budget.getBudgetId());
            stmt.executeUpdate();
            budget.setStatus(status);
        } catch (SQLException e) {
            throw new RuntimeException("Échec de la mise à jour du budget : " + e.getMessage(), e);
        }
    }

    public void deleteBudget(Budget budget) {
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM budgets WHERE id = ?")) {
            stmt.setString(1, budget.getBudgetId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Échec de la suppression du budget : " + e.getMessage(), e);
        }
    }

    /** Total of the expenses (positive number) that count against the budget. */
    public BigDecimal computeSpent(Budget budget, List<Transaction> transactions) {
        return transactions.stream()
                .filter(Transaction::isEffective)
                .filter(Transaction::isExpense)
                .filter(t -> budget.tracksAccount(t.getAccountId()))
                .filter(t -> budget.covers(t.getDate().toLocalDate()))
                .map(t -> t.getAmount().abs())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Active budgets of the user that an expense on this account and date would count against. */
    public List<Budget> findApplicableBudgets(User user, String accountId, LocalDate date) {
        return getBudgetsForUser(user).stream()
                .filter(Budget::isActive)
                .filter(b -> b.tracksAccount(accountId))
                .filter(b -> b.covers(date))
                .toList();
    }

    private Budget mapBudget(ResultSet rs) throws SQLException {
        LocalDate start = Database.parseDate(rs.getString("start_date"));
        LocalDate end = Database.parseDate(rs.getString("end_date"));
        if (start == null || end == null) {
            return null;
        }
        BudgetRules rules = new BudgetRules(
                rs.getInt("allow_over_budget") != 0,
                rs.getInt("auto_adjust_categories") != 0,
                rs.getInt("rollover_surplus") != 0,
                rs.getDouble("alert_threshold"),
                rs.getInt("grace_period_days"));

        BudgetPeriod period;
        try {
            period = BudgetPeriod.valueOf(rs.getString("period"));
        } catch (IllegalArgumentException | NullPointerException e) {
            period = BudgetPeriod.CUSTOM;
        }
        BudgetStatus status;
        try {
            status = BudgetStatus.valueOf(rs.getString("status"));
        } catch (IllegalArgumentException | NullPointerException e) {
            status = BudgetStatus.ACTIVE;
        }
        String linked = rs.getString("linked_accounts");
        List<String> linkedIds = (linked == null || linked.isBlank())
                ? new ArrayList<>()
                : new ArrayList<>(Arrays.asList(linked.split(",")));

        Budget budget = new Budget(
                rs.getString("id"),
                rs.getString("name"),
                rs.getString("description"),
                period,
                start,
                end,
                rs.getBigDecimal("total_income"),
                rs.getBigDecimal("savings_target"),
                status,
                linkedIds,
                rules);
        budget.setUserId(rs.getInt("user_id"));
        return budget;
    }
}
