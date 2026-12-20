package com.example.gestion.budgetisation;

import java.math.BigDecimal;

/**
 * @param allowOverBudget      expenses may exceed the spending limit
 * @param autoAdjustCategories reserved for category level budgets
 * @param rolloverSurplus      unspent money is carried to the next budget
 * @param alertThreshold       percentage of the limit that triggers a warning (0 = disabled)
 * @param gracePeriodDays      days after the end date during which expenses still count
 */
public record BudgetRules(boolean allowOverBudget,
                          boolean autoAdjustCategories,
                          boolean rolloverSurplus,
                          double alertThreshold,
                          int gracePeriodDays) {

    /** True if spending {@code newSpent} out of {@code limit} is acceptable under these rules. */
    public boolean isWithinLimit(BigDecimal newSpent, BigDecimal limit) {
        if (allowOverBudget || limit == null) {
            return true;
        }
        return newSpent.compareTo(limit) <= 0;
    }

    /** True if spending has reached the alert threshold. */
    public boolean isAlertReached(BigDecimal spent, BigDecimal limit) {
        if (alertThreshold <= 0 || limit == null || limit.signum() <= 0) {
            return false;
        }
        double pct = spent.doubleValue() / limit.doubleValue() * 100.0;
        return pct >= alertThreshold;
    }
}
