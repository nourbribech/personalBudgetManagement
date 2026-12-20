package com.example.gestion.account;

import java.math.BigDecimal;
import java.util.Currency;

public final class CurrentAccount extends Account {
    private BigDecimal overdraftLimit;
    private BigDecimal monthlyFee;
    private BigDecimal budgetAlertThreshold;

    public CurrentAccount(String accountId, String accountName,
                          Currency currency, BigDecimal balance,
                          BigDecimal overdraftLimit, BigDecimal monthlyFee,
                          BigDecimal budgetAlertThreshold) {
        super(accountId, accountName, AccountType.CURRENT, currency, balance);
        this.overdraftLimit = overdraftLimit != null ? overdraftLimit : BigDecimal.ZERO;
        this.monthlyFee = monthlyFee != null ? monthlyFee : BigDecimal.ZERO;
        this.budgetAlertThreshold = budgetAlertThreshold != null ? budgetAlertThreshold : BigDecimal.valueOf(100);
    }

    public CurrentAccount(String accountId, String accountName,
                          Currency currency, BigDecimal balance,
                          BigDecimal overdraftLimit, BigDecimal monthlyFee) {
        this(accountId, accountName, currency, balance, overdraftLimit, monthlyFee, BigDecimal.valueOf(100));
    }

    public BigDecimal getOverdraftLimit() { return overdraftLimit; }
    public BigDecimal getMonthlyFee() { return monthlyFee; }
    public BigDecimal getBudgetAlertThreshold() { return budgetAlertThreshold; }

    public void setOverdraftLimit(BigDecimal overdraftLimit) {
        this.overdraftLimit = overdraftLimit != null ? overdraftLimit : BigDecimal.ZERO;
    }

    public void setMonthlyFee(BigDecimal monthlyFee) {
        this.monthlyFee = monthlyFee != null ? monthlyFee : BigDecimal.ZERO;
    }

    public void setBudgetAlertThreshold(BigDecimal budgetAlertThreshold) {
        this.budgetAlertThreshold = budgetAlertThreshold;
    }

    @Override
    public BigDecimal getAvailableBalance() {
        return getBalance().add(overdraftLimit);
    }

    @Override
    public boolean canWithdraw(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return false;
        }
        return amount.compareTo(getAvailableBalance()) <= 0;
    }

    @Override
    protected String withdrawalRefusalReason(BigDecimal amount) {
        return String.format("Fonds insuffisants : disponible %,.2f %s (découvert inclus), demandé %,.2f.",
                getAvailableBalance(), getCurrency().getCurrencyCode(), amount);
    }
}
