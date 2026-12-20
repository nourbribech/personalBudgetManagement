package com.example.gestion.account;

import com.example.gestion.transaction.Transaction;
import com.example.gestion.transaction.TransactionStatus;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Currency;

public final class SavingsAccount extends Account {
    /** Annual interest rate as a fraction (0.02 = 2 %). */
    private BigDecimal interestRate;
    private BigDecimal minimumBalance;
    /** Maximum number of withdrawals per calendar month (0 = unlimited). */
    private int withdrawalLimit;
    private BigDecimal goalContributionRate;

    public SavingsAccount(String accountId, String accountName, Currency currency, BigDecimal balance,
                          BigDecimal interestRate, BigDecimal minimumBalance,
                          int withdrawalLimit, BigDecimal goalContributionRate) {
        super(accountId, accountName, AccountType.SAVINGS, currency, balance);
        this.interestRate = interestRate != null ? interestRate : BigDecimal.valueOf(0.02);
        this.minimumBalance = minimumBalance != null ? minimumBalance : BigDecimal.ZERO;
        this.withdrawalLimit = Math.max(0, withdrawalLimit);
        this.goalContributionRate = goalContributionRate != null ? goalContributionRate : BigDecimal.ZERO;
    }

    @Override
    public BigDecimal getAvailableBalance() {
        return getBalance().subtract(minimumBalance).max(BigDecimal.ZERO);
    }

    /** Number of withdrawals already made this month. */
    public long getWithdrawalsThisMonth() {
        YearMonth now = YearMonth.now();
        return getTransactions().stream()
                .filter(t -> t.getAmount() != null && t.getAmount().signum() < 0)
                .filter(t -> t.getStatus() != TransactionStatus.CANCELLED && t.getStatus() != TransactionStatus.FAILED)
                .map(Transaction::getDate)
                .filter(d -> d != null && YearMonth.from(d).equals(now))
                .count();
    }

    @Override
    public boolean canWithdraw(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return false;
        }
        if (withdrawalLimit > 0 && getWithdrawalsThisMonth() >= withdrawalLimit) {
            return false;
        }
        return getBalance().subtract(amount).compareTo(minimumBalance) >= 0;
    }

    @Override
    protected String withdrawalRefusalReason(BigDecimal amount) {
        if (withdrawalLimit > 0 && getWithdrawalsThisMonth() >= withdrawalLimit) {
            return "Limite de " + withdrawalLimit + " retrait(s) par mois atteinte pour le compte « "
                    + getAccountName() + " ».";
        }
        return String.format("Solde minimum de %,.2f %s non respecté : disponible %,.2f, demandé %,.2f.",
                minimumBalance, getCurrency().getCurrencyCode(), getAvailableBalance(), amount);
    }

    /** Interest earned over one year on the current balance. */
    public BigDecimal getProjectedAnnualInterest() {
        return getBalance().multiply(interestRate);
    }

    public BigDecimal getInterestRate() { return interestRate; }
    public BigDecimal getMinimumBalance() { return minimumBalance; }
    public int getWithdrawalLimit() { return withdrawalLimit; }
    public BigDecimal getGoalContributionRate() { return goalContributionRate; }

    public void setInterestRate(BigDecimal interestRate) {
        this.interestRate = interestRate != null ? interestRate : BigDecimal.ZERO;
    }
    public void setMinimumBalance(BigDecimal minimumBalance) {
        this.minimumBalance = minimumBalance != null ? minimumBalance : BigDecimal.ZERO;
    }
    public void setWithdrawalLimit(int withdrawalLimit) { this.withdrawalLimit = Math.max(0, withdrawalLimit); }
    public void setGoalContributionRate(BigDecimal goalContributionRate) {
        this.goalContributionRate = goalContributionRate != null ? goalContributionRate : BigDecimal.ZERO;
    }
}
