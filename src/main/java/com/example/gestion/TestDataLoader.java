package com.example.gestion;

import com.example.gestion.User.User;
import com.example.gestion.account.*;
import com.example.gestion.budgetisation.Category;
import com.example.gestion.service.AccountService;
import com.example.gestion.service.TransactionService;
import com.example.gestion.service.UserService;
import com.example.gestion.transaction.Transaction;
import com.example.gestion.transaction.TransactionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Currency;

public class TestDataLoader {

    public static void main(String[] args) {
        System.out.println("Starting Test Data Loader...\n");

        // Initialize database with clean start
        System.out.println("Initializing database...");
        Database.initialize();

        // Wait for database to be fully ready
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Add test users
        System.out.println("\nCreating test users...");

        if (!UserService.addUser("admin", "admin123", "ADMIN")) {
            System.out.println("Admin already exists or couldn't be created");
        } else {
            System.out.println("Admin created (admin/admin123)");
        }

        if (!UserService.addUser("john", "password123", "USER")) {
            System.out.println("John already exists");
        } else {
            System.out.println("John created (john/password123)");
        }

        if (!UserService.addUser("alice", "alicepass", "USER")) {
            System.out.println("Alice already exists");
        } else {
            System.out.println("Alice created (alice/alicepass)");
        }

        if (!UserService.addUser("emma", "emma123", "USER")) {
            System.out.println("Emma already exists");
        } else {
            System.out.println("Emma created (emma/emma123)");
        }

        // Show all users
        UserService.printAllUsers();

        // Fetch users
        System.out.println("\nFetching users...");
        User john = UserService.getUserByUsername("john");
        User alice = UserService.getUserByUsername("alice");
        User admin = UserService.getUserByUsername("admin");

        if (john == null) {
            System.err.println("Failed to fetch John!");
            return;
        }
        if (alice == null) {
            System.err.println("Failed to fetch Alice!");
            return;
        }
        if (admin == null) {
            System.err.println("Failed to fetch Admin!");
            return;
        }

        System.out.println("Users fetched successfully");

        // Create accounts
        System.out.println("\nCreating accounts...");
        AccountService accountService = AccountService.getInstance();

        // John's accounts
        try {
            Account johnChecking = new CurrentAccount(
                    "JOHN-CHECK-" + System.currentTimeMillis(),
                    "John's Main Checking",
                    Currency.getInstance("USD"),
                    new BigDecimal("1500.00"),
                    new BigDecimal("500.00"),
                    new BigDecimal("5.00"),
                    BigDecimal.ZERO
            );
            accountService.addAccount(johnChecking, john);
            john.addAccount(johnChecking);
            System.out.println("John's Checking: $1500.00");

            Account johnSavings = new SavingsAccount(
                    "JOHN-SAVE-" + System.currentTimeMillis(),
                    "John's Savings",
                    Currency.getInstance("USD"),
                    new BigDecimal("3000.00"),
                    new BigDecimal("0.015"),
                    new BigDecimal("100.00"),
                    0,
                    BigDecimal.ZERO
            );
            accountService.addAccount(johnSavings, john);
            john.addAccount(johnSavings);
            System.out.println("John's Savings: $3000.00");

        } catch (Exception e) {
            System.err.println("Error creating John's accounts: " + e.getMessage());
        }

        // Alice's accounts
        try {
            Account aliceSavings = new SavingsAccount(
                    "ALICE-SAVE-" + System.currentTimeMillis(),
                    "Alice's High-Yield Savings",
                    Currency.getInstance("USD"),
                    new BigDecimal("5000.00"),
                    new BigDecimal("0.025"),
                    new BigDecimal("500.00"),
                    3,
                    BigDecimal.ZERO
            );
            accountService.addAccount(aliceSavings, alice);
            alice.addAccount(aliceSavings);
            System.out.println("Alice's Savings: $5000.00");

            Account aliceChecking = new CurrentAccount(
                    "ALICE-CHECK-" + System.currentTimeMillis(),
                    "Alice's Everyday Checking",
                    Currency.getInstance("USD"),
                    new BigDecimal("2000.00"),
                    new BigDecimal("1000.00"),
                    new BigDecimal("0.00"),
                    BigDecimal.ZERO
            );
            accountService.addAccount(aliceChecking, alice);
            alice.addAccount(aliceChecking);
            System.out.println("Alice's Checking: $2000.00");

        } catch (Exception e) {
            System.err.println("Error creating Alice's accounts: " + e.getMessage());
        }

        // Add sample transactions
        System.out.println("\nCreating sample transactions...");
        TransactionService txService = TransactionService.getInstance();

        // Get John's first account
        if (!john.getAccounts().isEmpty()) {
            Account johnAccount = john.getAccounts().get(0);
            try {
                Transaction tx1 = new Transaction(
                        "TX-JOHN-" + System.currentTimeMillis() + "-001",
                        johnAccount.getAccountId(),
                        LocalDateTime.now().minusDays(2),
                        new BigDecimal("-85.75"),
                        "Whole Foods Groceries",
                        TransactionStatus.COMPLETED,
                        Category.FOOD,
                        new ArrayList<>(),
                        "Weekly grocery shopping",
                        false,
                        null,
                        BigDecimal.ZERO
                );
                johnAccount.addTransaction(tx1);
                txService.record(java.util.List.of(tx1), java.util.List.of(johnAccount));
                System.out.println("John: Grocery shopping -$85.75");

                Transaction tx2 = new Transaction(
                        "TX-JOHN-" + System.currentTimeMillis() + "-002",
                        johnAccount.getAccountId(),
                        LocalDateTime.now().minusDays(1),
                        new BigDecimal("2500.00"),
                        "Monthly Salary",
                        TransactionStatus.COMPLETED,
                        Category.SALARY,
                        new ArrayList<>(),
                        "October salary deposit",
                        false,
                        null,
                        BigDecimal.ZERO
                );
                johnAccount.addTransaction(tx2);
                txService.record(java.util.List.of(tx2), java.util.List.of(johnAccount));
                System.out.println("John: Salary +$2500.00");

            } catch (Exception e) {
                System.err.println("Error adding John's transactions: " + e.getMessage());
            }
        }

        // Get Alice's first account
        if (!alice.getAccounts().isEmpty()) {
            Account aliceAccount = alice.getAccounts().get(0);
            try {
                Transaction tx3 = new Transaction(
                        "TX-ALICE-" + System.currentTimeMillis() + "-001",
                        aliceAccount.getAccountId(),
                        LocalDateTime.now().minusDays(5),
                        new BigDecimal("-1200.00"),
                        "Monthly Rent",
                        TransactionStatus.COMPLETED,
                        Category.HOUSING,
                        new ArrayList<>(),
                        "October apartment rent",
                        false,
                        null,
                        BigDecimal.ZERO
                );
                aliceAccount.addTransaction(tx3);
                txService.record(java.util.List.of(tx3), java.util.List.of(aliceAccount));
                System.out.println("Alice: Rent payment -$1200.00");

            } catch (Exception e) {
                System.err.println("Error adding Alice's transactions: " + e.getMessage());
            }
        }

        System.out.println("\n" + "=".repeat(50));
        System.out.println("DATABASE POPULATED SUCCESSFULLY!");
        System.out.println("=".repeat(50));
        System.out.println("\nLOGIN CREDENTIALS:");
        System.out.println("  Administrator: admin / admin123");
        System.out.println("  Regular User: john / password123");
        System.out.println("  Regular User: alice / alicepass");
        System.out.println("  Regular User: emma / emma123");
        System.out.println("\nApplication is ready to use!");
    }
}