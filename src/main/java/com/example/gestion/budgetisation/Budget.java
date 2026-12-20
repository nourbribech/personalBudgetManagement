package com.example.gestion.budgetisation;

import com.example.gestion.exception.BudgetExceededException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Budget {
    private final String budgetId;
    private int userId;
    private String name;
    private String description;
    private BudgetPeriod period;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalIncome;
    private BigDecimal savingsTarget;
    private BudgetStatus status;
    private final ArrayList<String> linkedAccountIds;
    private BudgetRules rules;

    public Budget(String budgetId, String name, String description, BudgetPeriod period,
                  LocalDate startDate, LocalDate endDate, BigDecimal totalIncome, BigDecimal savingsTarget,
                  BudgetStatus status, List<String> linkedAccountIds, BudgetRules rules) {
        this.budgetId = budgetId;
        this.name = name;
        this.description = description;
        this.period = period != null ? period : BudgetPeriod.CUSTOM;
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalIncome = totalIncome != null ? totalIncome : BigDecimal.ZERO;
        this.savingsTarget = savingsTarget != null ? savingsTarget : BigDecimal.ZERO;
        this.status = status != null ? status : BudgetStatus.ACTIVE;
        this.linkedAccountIds = linkedAccountIds != null ? new ArrayList<>(linkedAccountIds) : new ArrayList<>();
        this.rules = rules != null ? rules : new BudgetRules(false, false, false, 80, 0);
    }

    public String getBudgetId() { return budgetId; }
    public int getUserId() { return userId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BudgetPeriod getPeriod() { return period; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BigDecimal getTotalIncome() { return totalIncome; }
    public BigDecimal getSavingsTarget() { return savingsTarget; }
    public BudgetStatus getStatus() { return status; }
    public ArrayList<String> getLinkedAccountIds() { return linkedAccountIds; }
    public BudgetRules getRules() { return rules; }

    public void setUserId(int userId) { this.userId = userId; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setStatus(BudgetStatus status) { this.status = status; }
    public void setRules(BudgetRules rules) { this.rules = rules; }

    /** Money available for expenses: income minus the savings target. */
    public BigDecimal getSpendingLimit() {
        return totalIncome.subtract(savingsTarget).max(BigDecimal.ZERO);
    }

    /** True if an expense on {@code date} counts against this budget (grace period included). */
    public boolean covers(LocalDate date) {
        if (date == null || startDate == null || endDate == null) return false;
        LocalDate lastDay = endDate.plusDays(Math.max(0, rules.gracePeriodDays()));
        return !date.isBefore(startDate) && !date.isAfter(lastDay);
    }

    /** True if the transaction's account is tracked by this budget (no linked account = all accounts). */
    public boolean tracksAccount(String accountId) {
        return linkedAccountIds.isEmpty() || linkedAccountIds.contains(accountId);
    }

    public boolean isActive() { return status == BudgetStatus.ACTIVE; }

    /** Throws if adding {@code expense} to {@code alreadySpent} breaks the budget rules. */
    public void checkExpense(BigDecimal alreadySpent, BigDecimal expense) throws BudgetExceededException {
        BigDecimal newSpent = alreadySpent.add(expense.abs());
        if (!rules.isWithinLimit(newSpent, getSpendingLimit())) {
            throw new BudgetExceededException(String.format(
                    "Cette dépense dépasse le budget « %s » : %,.2f / %,.2f.",
                    name, newSpent, getSpendingLimit()));
        }
    }

    @Override
    public String toString() { return name; }
}
