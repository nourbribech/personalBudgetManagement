package com.example.gestion.service;
import com.example.gestion.account.Account;


import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
public class AccountService {

    // ---------------- SINGLETON ----------------
    //A Singleton means:
    //Only ONE instance of the service exists in your whole application.
    //All controllers share the same data.
    //No duplicates.
    //No inconsistencies.
    //Without a singleton, every UI screen would create its own AccountService, meaning:
    // AddAccount UI would have its own list ViewAccounts UI would have its own list AddTransaction UI would have its own lis
    private static AccountService instance;

    public static AccountService getInstance() {
        if (instance == null) instance = new AccountService();
        return instance;
    }

    // --------------------------------------------

    private final Map<String, Account> accounts = new HashMap<>();

    private AccountService() {}

    // ---------------- CRUD METHODS ----------------

    /** Create and add an account */
    public void addAccount(Account account) {
        accounts.put(account.getAccountId(), account);
    }

    /** Returns all accounts */
    public List<Account> getAllAccounts() {
        return new ArrayList<>(accounts.values());
    }

    /** Returns accounts of a specific type (current / savings) */
    public List<Account> getAccountsByType(String typeName) {
        return accounts.values()
                .stream()
                .filter(a -> a.getType().name().equalsIgnoreCase(typeName))
                .collect(Collectors.toList());
    }

    /** Find by account ID */
    public Account getAccountById(String id) {
        return accounts.get(id);
    }

    /** Remove an account */
    public boolean deleteAccount(String id) {
        return accounts.remove(id) != null;
    }

    // ---------------- HELPERS ----------------

    /** Generate unique account IDs */
    public String generateAccountId() {
        return "ACC-" + UUID.randomUUID();
    }

    /** Get total balance across all accounts */
    public BigDecimal getTotalBalance() {
        return accounts.values().stream()
                .map(Account::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Search accounts by name (case insensitive) */
    public List<Account> searchByName(String keyword) {
        return accounts.values().stream()
                .filter(a -> a.getAccountName().toLowerCase().contains(keyword.toLowerCase()))
                .collect(Collectors.toList());
    }
}
