package com.example.gestion.Analysis;

import com.example.gestion.User.User;
import com.example.gestion.budgetisation.Budget;
import com.example.gestion.budgetisation.BudgetRuleEvaluator;
import com.example.gestion.budgetisation.Category;
import com.example.gestion.transaction.Transaction;
import com.example.gestion.transaction.TransactionFilter;
import com.example.gestion.transaction.TransactionMapper;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class BasicFinancialAnalyzer implements FinancialAnalyzer {
    private final List<TransactionFilter> filters;
    private final List<TransactionMapper<?>> mappers;
    private final List<MetricCalculator> metrics;
    private final List<BudgetRuleEvaluator> budgetRules;

    public BasicFinancialAnalyzer(List<TransactionFilter> filters,
                                  List<TransactionMapper<?>> mappers,
                                  List<MetricCalculator> metrics,
                                  List<BudgetRuleEvaluator> budgetRules) {
        this.filters = filters != null ? filters : Collections.emptyList();
        this.mappers = mappers != null ? mappers : Collections.emptyList();
        this.metrics = metrics != null ? metrics : Collections.emptyList();
        this.budgetRules = budgetRules != null ? budgetRules : Collections.emptyList();
    }

    /** Analyzer without custom filters or rules. */
    public BasicFinancialAnalyzer() {
        this(null, null, null, null);
    }

    @Override
    public AnalysisResult analyze(User user) {
        List<Transaction> all = user.getAccounts().stream()
                .flatMap(acc -> acc.getTransactions().stream())
                .collect(Collectors.toList());
        return analyze(user, all);
    }

    /** Analyzes an explicit list of transactions (internal transfers are not income nor expenses). */
    public AnalysisResult analyze(User user, List<Transaction> transactions) {
        List<Transaction> filtered = transactions.stream()
                .filter(Transaction::isEffective)
                .collect(Collectors.toList());
        for (TransactionFilter filter : filters) {
            filtered = filter.filterTransactions(filtered);
        }
        final List<Transaction> retained = filtered;

        BigDecimal totalIncome = retained.stream()
                .filter(Transaction::isIncome)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpense = retained.stream()
                .filter(Transaction::isExpense)
                .map(tx -> tx.getAmount().abs())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netBalance = totalIncome.subtract(totalExpense);

        // Expenses per category (positive values), biggest first
        Map<String, BigDecimal> spendingByCategory = retained.stream()
                .filter(Transaction::isExpense)
                .collect(Collectors.groupingBy(
                        tx -> (tx.getCategory() != null ? tx.getCategory() : Category.OTHER).getDisplayName(),
                        Collectors.mapping(tx -> tx.getAmount().abs(),
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))))
                .entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));

        List<Budget> budgets = user.getBudgets();
        List<Transaction> violatingTransactions = budgets.stream()
                .flatMap(budget -> retained.stream()
                        .filter(tx -> budgetRules.stream().anyMatch(rule -> !rule.evaluate(budget, tx))))
                .distinct()
                .collect(Collectors.toList());

        return new AnalysisResult(
                user.getUserId(),
                totalIncome,
                totalExpense,
                netBalance,
                violatingTransactions,
                spendingByCategory);
    }
}
