package com.example.gestion.service;

import com.example.gestion.Database;
import com.example.gestion.User.User;
import com.example.gestion.account.Account;
import com.example.gestion.account.AccountStatus;
import com.example.gestion.account.AccountType;
import com.example.gestion.account.CurrentAccount;
import com.example.gestion.account.SavingsAccount;
import com.example.gestion.transaction.Transaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;

public class AccountService {
    private static AccountService instance;

    private AccountService() {}

    public static synchronized AccountService getInstance() {
        if (instance == null) instance = new AccountService();
        return instance;
    }

    /** Active accounts of the user, with their transactions loaded. */
    public List<Account> getAccountsForUser(User user) {
        return loadAccounts("SELECT * FROM accounts WHERE user_id = ? AND status = 'ACTIVE' ORDER BY name", user);
    }

    /** All accounts of the user whatever their status, with their transactions loaded. */
    public List<Account> getAllAccountsForUser(User user) {
        return loadAccounts("SELECT * FROM accounts WHERE user_id = ? ORDER BY status, name", user);
    }

    public Account getAccountById(String accountId, User user) {
        String sql = "SELECT * FROM accounts WHERE id = ? AND user_id = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accountId);
            ps.setInt(2, user.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Account account = mapAccount(rs);
                    if (account != null) loadTransactionsForAccount(account);
                    return account;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error getting account by ID: " + e.getMessage());
        }
        return null;
    }

    public void addAccount(Account account, User user) {
        String sql = """
            INSERT INTO accounts
            (id, user_id, name, type, currency, balance, status, creation_date,
             overdraft, monthly_fee, interest_rate, minimum_balance, withdrawal_limit,
             goal_contribution_rate, budget_alert_threshold)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, account.getAccountId());
            ps.setInt(2, user.getId());
            ps.setString(3, account.getAccountName());
            ps.setString(4, account.getType().name());
            ps.setString(5, account.getCurrency().getCurrencyCode());
            ps.setBigDecimal(6, account.getBalance());
            ps.setString(7, account.getStatus().name());
            ps.setString(8, account.getCreationDate().toString());
            bindTypeSpecificColumns(ps, account, 9);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Échec de la création du compte : " + e.getMessage(), e);
        }
    }

    /** Saves the editable fields of an account (name and type specific options). */
    public void updateAccount(Account account) {
        String sql = """
            UPDATE accounts SET name = ?, overdraft = ?, monthly_fee = ?, interest_rate = ?,
                   minimum_balance = ?, withdrawal_limit = ?, goal_contribution_rate = ?,
                   budget_alert_threshold = ?
            WHERE id = ?
        """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, account.getAccountName());
            bindTypeSpecificColumns(ps, account, 2);
            ps.setString(9, account.getAccountId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Échec de la modification du compte : " + e.getMessage(), e);
        }
    }

    public void updateAccountStatus(Account account) {
        executeUpdate("UPDATE accounts SET status = ? WHERE id = ?", account.getStatus().name(), account.getAccountId());
    }

    public void updateAccountBalance(Account account) {
        executeUpdate("UPDATE accounts SET balance = ? WHERE id = ?", account.getBalance(), account.getAccountId());
    }

    /** Deletes the account and (ON DELETE CASCADE) its transactions. */
    public void deleteAccount(String accountId, User user) {
        String sql = "DELETE FROM accounts WHERE id = ? AND user_id = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accountId);
            ps.setInt(2, user.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Échec de la suppression du compte : " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Binds overdraft, monthly_fee, interest_rate, minimum_balance, withdrawal_limit,
     *  goal_contribution_rate and budget_alert_threshold starting at parameter {@code start}. */
    private void bindTypeSpecificColumns(PreparedStatement ps, Account account, int start) throws SQLException {
        BigDecimal overdraft = BigDecimal.ZERO, fee = BigDecimal.ZERO, rate = BigDecimal.ZERO,
                minBalance = BigDecimal.ZERO, goal = BigDecimal.ZERO, alert = BigDecimal.valueOf(100);
        int limit = 0;
        if (account instanceof SavingsAccount s) {
            rate = s.getInterestRate();
            minBalance = s.getMinimumBalance();
            limit = s.getWithdrawalLimit();
            goal = s.getGoalContributionRate();
        } else if (account instanceof CurrentAccount c) {
            overdraft = c.getOverdraftLimit();
            fee = c.getMonthlyFee();
            if (c.getBudgetAlertThreshold() != null) alert = c.getBudgetAlertThreshold();
        }
        ps.setBigDecimal(start, overdraft);
        ps.setBigDecimal(start + 1, fee);
        ps.setBigDecimal(start + 2, rate);
        ps.setBigDecimal(start + 3, minBalance);
        ps.setInt(start + 4, limit);
        ps.setBigDecimal(start + 5, goal);
        ps.setBigDecimal(start + 6, alert);
    }

    private List<Account> loadAccounts(String sql, User user) {
        List<Account> accounts = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, user.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Account account = mapAccount(rs);
                    if (account != null) {
                        accounts.add(account);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading accounts: " + e.getMessage());
        }
        accounts.forEach(this::loadTransactionsForAccount);
        return accounts;
    }

    private Account mapAccount(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String name = rs.getString("name");
        BigDecimal balance = orZero(rs.getBigDecimal("balance"));

        Currency currency;
        try {
            currency = Currency.getInstance(rs.getString("currency"));
        } catch (IllegalArgumentException | NullPointerException e) {
            currency = Currency.getInstance("TND");
        }

        AccountType type;
        try {
            type = AccountType.valueOf(rs.getString("type"));
        } catch (IllegalArgumentException | NullPointerException e) {
            System.err.println("Skipping account " + id + ": unknown type " + rs.getString("type"));
            return null;
        }

        Account account;
        if (type == AccountType.SAVINGS) {
            BigDecimal rate = rs.getBigDecimal("interest_rate");
            account = new SavingsAccount(id, name, currency, balance,
                    rate != null ? rate : BigDecimal.valueOf(0.02),
                    orZero(rs.getBigDecimal("minimum_balance")),
                    rs.getInt("withdrawal_limit"),
                    orZero(rs.getBigDecimal("goal_contribution_rate")));
        } else {
            BigDecimal alert = rs.getBigDecimal("budget_alert_threshold");
            account = new CurrentAccount(id, name, currency, balance,
                    orZero(rs.getBigDecimal("overdraft")),
                    orZero(rs.getBigDecimal("monthly_fee")),
                    alert != null ? alert : BigDecimal.valueOf(100));
        }

        try {
            account.setStatus(AccountStatus.valueOf(rs.getString("status")));
        } catch (IllegalArgumentException | NullPointerException e) {
            account.setStatus(AccountStatus.ACTIVE);
        }
        account.setCreationDate(Database.parseDate(rs.getString("creation_date")));
        return account;
    }

    /** Loads stored transactions into the account list without changing the balance. */
    private void loadTransactionsForAccount(Account account) {
        List<Transaction> txs = TransactionService.getInstance().getTransactionsForAccount(account.getAccountId());
        account.getTransactions().clear();
        account.getTransactions().addAll(txs);
    }

    private void executeUpdate(String sql, Object first, String id) {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (first instanceof BigDecimal bd) {
                ps.setBigDecimal(1, bd);
            } else {
                ps.setObject(1, first);
            }
            ps.setString(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur base de données : " + e.getMessage(), e);
        }
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
