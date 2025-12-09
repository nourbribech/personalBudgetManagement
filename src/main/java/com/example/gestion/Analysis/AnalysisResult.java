package com.example.gestion.Analysis;
import com.example.gestion.transaction.Transaction;
import java.math.BigDecimal;
import java.util.Map;
import java.util.List;
public record AnalysisResult(
        int userId,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal netBalance,
        List<Transaction> violatingTransactions,
        Map<String, BigDecimal> spendingByCategory
) {
    public int getUserId() {
        return userId;
    }

    public BigDecimal getTotalIncome() {
        return totalIncome;
    }

    public BigDecimal getTotalExpense() {
        return totalExpense;
    }

    public BigDecimal getNetBalance() {
        return netBalance;
    }

    public List<Transaction> getViolatingTransactions() {
        return violatingTransactions;
    }

    public Map<String, BigDecimal> getSpendingByCategory() {
        return spendingByCategory;
    }
}