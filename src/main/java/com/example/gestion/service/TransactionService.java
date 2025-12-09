package com.example.gestion.service;

import com.example.gestion.transaction.Transaction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class TransactionService {

    private static TransactionService instance;

    // Stores transactions by accountId
    private final HashMap<String, ArrayList<Transaction>> transactionMap;

    private TransactionService() {
        transactionMap = new HashMap<>();
    }

    public static synchronized TransactionService getInstance() {
        if (instance == null) {
            instance = new TransactionService();
        }
        return instance;
    }

    // ---------------------------
    //       CRUD OPERATIONS
    // ---------------------------

    public void addTransaction(Transaction transaction) {
        transactionMap
                .computeIfAbsent(transaction.getAccountId(), id -> new ArrayList<>())
                .add(transaction);
    }

    public List<Transaction> getTransactionsForAccount(String accountId) {
        return transactionMap.getOrDefault(accountId, new ArrayList<>());
    }

    public List<Transaction> getAllTransactions() {
        List<Transaction> all = new ArrayList<>();
        for (var list : transactionMap.values()) {
            all.addAll(list);
        }
        return all;
    }

    public boolean deleteTransaction(String accountId, String transactionId) {
        var list = transactionMap.get(accountId);
        if (list == null) return false;

        return list.removeIf(t -> t.getTransactionId().equals(transactionId));
    }
}
