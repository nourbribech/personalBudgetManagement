package com.example.gestion.budgetisation;

import java.time.LocalDate;

public enum BudgetPeriod {
    MONTHLY("Mensuel"),
    QUARTERLY("Trimestriel"),
    YEARLY("Annuel"),
    CUSTOM("Personnalisé");

    private final String displayName;
    BudgetPeriod(String displayName) { this.displayName = displayName; }
    public String getDisplayName() { return displayName; }

    /** End date (inclusive) of a period starting at {@code start}; null for CUSTOM. */
    public LocalDate endDateFrom(LocalDate start) {
        if (start == null) return null;
        return switch (this) {
            case MONTHLY -> start.plusMonths(1).minusDays(1);
            case QUARTERLY -> start.plusMonths(3).minusDays(1);
            case YEARLY -> start.plusYears(1).minusDays(1);
            case CUSTOM -> null;
        };
    }

    @Override
    public String toString() { return displayName; }
}
