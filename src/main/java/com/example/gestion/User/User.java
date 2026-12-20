package com.example.gestion.User;

import com.example.gestion.account.Account;
import com.example.gestion.budgetisation.Budget;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class User {
    private int userId;
    private String username;
    private final String password;
    private LocalDateTime registrationDate;
    private UserRole role;
    private List<Account> accounts;
    private final List<Budget> budgets;

    public User(int userId, String username, String password, UserRole role) {
        this(userId, username, password, role, LocalDateTime.now());
    }

    public User(int userId, String username, String password, UserRole role, LocalDateTime registrationDate) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.registrationDate = registrationDate != null ? registrationDate : LocalDateTime.now();
        this.role = role != null ? role : UserRole.USER;
        this.accounts = new ArrayList<>();
        this.budgets = new ArrayList<>();
    }

    public int getUserId() { return userId; }
    public int getId() { return userId; }
    public String getUsername() { return username; }
    public LocalDateTime getRegistrationDate() { return registrationDate; }
    public UserRole getRole() { return role; }
    public boolean isAdmin() { return role == UserRole.ADMIN; }

    public List<Account> getAccounts() { return accounts; }
    public void addAccount(Account account) { accounts.add(account); }
    public void setAccounts(List<Account> accounts) {
        this.accounts = accounts != null ? new ArrayList<>(accounts) : new ArrayList<>();
    }

    public List<Budget> getBudgets() { return budgets; }
    public void addBudget(Budget budget) { budgets.add(budget); }
    public void setBudgets(List<Budget> budgets) {
        this.budgets.clear();
        if (budgets != null) this.budgets.addAll(budgets);
    }

    public void setUserId(int userId) { this.userId = userId; }
    public void setUsername(String username) { this.username = username; }
    public void setRole(UserRole role) { this.role = role; }
    public void setRegistrationDate(LocalDateTime registrationDate) { this.registrationDate = registrationDate; }

    @Override
    public String toString() { return username; }
}
