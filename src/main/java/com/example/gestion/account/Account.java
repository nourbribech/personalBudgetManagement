package com.example.gestion.account;

import com.example.gestion.exception.InactiveAccountException;
import com.example.gestion.exception.InsufficientFundsException;
import com.example.gestion.transaction.Transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;

public sealed abstract class Account permits CurrentAccount, SavingsAccount {
    private final String accountId;
    private String accountName;
    private final AccountType type;
    private final Currency currency;
    private BigDecimal balance;
    private AccountStatus status;
    private LocalDate creationDate;
    private final ArrayList<Transaction> transactions;

    protected Account(String accountId, String accountName, AccountType type, Currency currency, BigDecimal balance) {
        this.accountId = accountId;
        this.accountName = accountName;
        this.type = type;
        this.currency = currency;
        this.balance = balance != null ? balance : BigDecimal.ZERO;
        this.status = AccountStatus.ACTIVE;
        this.creationDate = LocalDate.now();
        this.transactions = new ArrayList<>();
    }

    public String getAccountId() { return accountId; }
    public String getAccountName() { return accountName; }
    public AccountType getType() { return type; }
    public AccountType getAccountType() { return type; }
    public Currency getCurrency() { return currency; }
    public BigDecimal getBalance() { return balance; }
    public AccountStatus getStatus() { return status; }
    public boolean isActive() { return status == AccountStatus.ACTIVE; }
    public LocalDate getCreationDate() { return creationDate; }
    public ArrayList<Transaction> getTransactions() { return transactions; }

    public void setAccountName(String accountName) { this.accountName = accountName; }
    public void setStatus(AccountStatus status) { this.status = status != null ? status : AccountStatus.ACTIVE; }
    public void setCreationDate(LocalDate creationDate) {
        if (creationDate != null) this.creationDate = creationDate;
    }
    public void setBalance(BigDecimal balance) {
        this.balance = balance != null ? balance : BigDecimal.ZERO;
    }

    /** Applies a transaction to the balance after checking the account rules. */
    public void addTransaction(Transaction tx) throws InsufficientFundsException, InactiveAccountException {
        if (status != AccountStatus.ACTIVE) {
            throw new InactiveAccountException("Le compte « " + accountName + " » n'est pas actif.");
        }
        if (tx.getAmount() == null) {
            throw new IllegalArgumentException("Montant de transaction invalide");
        }
        if (tx.getAmount().signum() < 0 && !canWithdraw(tx.getAmount().abs())) {
            throw new InsufficientFundsException(withdrawalRefusalReason(tx.getAmount().abs()));
        }
        transactions.add(tx);
        balance = balance.add(tx.getAmount());
    }

    public abstract boolean canWithdraw(BigDecimal amount);

    /** Human readable reason used when {@link #canWithdraw} refuses a withdrawal. */
    protected String withdrawalRefusalReason(BigDecimal amount) {
        return "Fonds insuffisants sur le compte « " + accountName + " ».";
    }

    /** Balance that can still be spent (balance + overdraft, or balance - minimum). */
    public abstract BigDecimal getAvailableBalance();

    @Override
    public String toString() {
        return accountName + " (" + type.getDisplayName() + ") - "
                + String.format("%,.2f", balance) + " " + currency.getCurrencyCode();
    }
}
