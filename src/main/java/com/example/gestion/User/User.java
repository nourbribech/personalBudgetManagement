package com.example.gestion.User;
import java.util.List;
import java.util.ArrayList;
import com.example.gestion.account.Account;
import com.example.gestion.budgetisation.Budget;


import java.time.LocalDateTime;
public  class User {
    private  int userId;
    private  String username;
    private  String password;

    private  LocalDateTime registrationDate;
    private UserRole role;
    private List<Account> accounts;
    private List<Budget> budgets;
    public  User(int userId, String username,String password,UserRole role)
    {
        this.userId=userId;
        this.username=username;
        this.password=password;
        this.registrationDate=LocalDateTime.now();
        this.role=role;
        this.accounts = new ArrayList<>();
        this.budgets = new ArrayList<>();
    }


    //getters
    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public LocalDateTime getRegistrationDate() { return registrationDate; }

    public UserRole getRole() {
        return role;
    }
    // Accounts
    public List<Account> getAccounts() {
        return accounts;
    }

    public void addAccount(Account account) {
        accounts.add(account);
    }

    // Budgets
    public List<Budget> getBudgets() {
        return budgets;
    }

    public void addBudget(Budget budget) {
        budgets.add(budget);
    }

    //setters
    public void setUserId(int userId) { this.userId=userId; }
    public void setUsername(String username) { this.username=username; }

    public void setRole(UserRole role) {
        this.role = role;
    }
}
