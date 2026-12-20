package com.example.gestion.budgetisation;

import java.util.Arrays;
import java.util.List;

public enum Category {
    HOUSING("Logement", CategoryType.EXPENSE),
    FOOD("Alimentation", CategoryType.EXPENSE),
    TRANSPORT("Transport", CategoryType.EXPENSE),
    UTILITIES("Factures", CategoryType.EXPENSE),
    SHOPPING("Shopping", CategoryType.EXPENSE),
    HEALTH("Santé", CategoryType.EXPENSE),
    EDUCATION("Éducation", CategoryType.EXPENSE),
    ENTERTAINMENT("Loisirs", CategoryType.EXPENSE),
    OTHER("Autre dépense", CategoryType.EXPENSE),

    SALARY("Salaire", CategoryType.INCOME),
    FREELANCE("Freelance", CategoryType.INCOME),
    INVESTMENT("Investissement", CategoryType.INCOME),
    OTHER_INCOME("Autre revenu", CategoryType.INCOME);

    private final String displayName;
    private final CategoryType type;

    Category(String displayName, CategoryType type) {
        this.displayName = displayName;
        this.type = type;
    }

    public String getDisplayName() { return displayName; }
    public CategoryType getType() { return type; }

    public static List<Category> ofType(CategoryType type) {
        return Arrays.stream(values()).filter(c -> c.type == type).toList();
    }

    /** Lenient lookup used when reading the database. */
    public static Category fromString(String value) {
        if (value == null || value.isBlank()) return OTHER;
        try {
            return valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }

    @Override
    public String toString() { return displayName; }
}
