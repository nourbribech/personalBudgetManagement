package com.example.gestion.service;

import com.example.gestion.Database;
import com.example.gestion.account.Account;
import com.example.gestion.budgetisation.Category;
import com.example.gestion.transaction.Transaction;
import com.example.gestion.transaction.TransactionStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TransactionService {

    private static TransactionService instance;

    private static final String INSERT_SQL = """
            INSERT INTO transactions
            (id, account_id, date, amount, description, status, category, notes, tags, is_transfer, to_account_id, fees)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private TransactionService() {}

    public static synchronized TransactionService getInstance() {
        if (instance == null) instance = new TransactionService();
        return instance;
    }

    /** Inserts a transaction without touching any balance. */
    public void addTransaction(Transaction t) {
        try (Connection conn = Database.getConnection()) {
            insert(conn, t);
        } catch (SQLException e) {
            throw new RuntimeException("Échec de l'enregistrement de la transaction : " + e.getMessage(), e);
        }
    }

    /**
     * Saves transactions that were already applied to the given accounts (see
     * {@link Account#addTransaction}) and persists the new balances, all in one database transaction.
     */
    public void record(List<Transaction> transactions, List<Account> touchedAccounts) {
        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (Transaction t : transactions) {
                    insert(conn, t);
                }
                try (PreparedStatement ps = conn.prepareStatement("UPDATE accounts SET balance = ? WHERE id = ?")) {
                    for (Account a : touchedAccounts) {
                        ps.setBigDecimal(1, a.getBalance());
                        ps.setString(2, a.getAccountId());
                        ps.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Échec de l'enregistrement de la transaction : " + e.getMessage(), e);
        }
    }

    public List<Transaction> getTransactionsForAccount(String accountId) {
        return query("SELECT * FROM transactions WHERE account_id = ? ORDER BY date DESC", accountId);
    }

    /** All transactions of all accounts (active or not) owned by the user. */
    public List<Transaction> getTransactionsForUser(int userId) {
        return query("""
                SELECT t.* FROM transactions t
                JOIN accounts a ON a.id = t.account_id
                WHERE a.user_id = ?
                ORDER BY t.date DESC
                """, userId);
    }

    /**
     * Deletes a transaction and reverses its effect on the account balance. For a transfer, the
     * matching leg on the other account is deleted and reversed too.
     */
    public void deleteTransaction(String transactionId) {
        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (String id : relatedIds(transactionId)) {
                    Transaction t = findById(conn, id);
                    if (t == null) continue;
                    if (t.isEffective()) {
                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE accounts SET balance = balance - ? WHERE id = ?")) {
                            ps.setBigDecimal(1, t.getAmount());
                            ps.setString(2, t.getAccountId());
                            ps.executeUpdate();
                        }
                    }
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM transactions WHERE id = ?")) {
                        ps.setString(1, id);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Échec de la suppression : " + e.getMessage(), e);
        }
    }

    public void updateTransactionStatus(String transactionId, TransactionStatus status) {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE transactions SET status = ? WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setString(2, transactionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Échec de la mise à jour : " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ helpers

    /**
     * A transfer is stored as up to three rows sharing a prefix: "-W" (withdrawal), "-D" (deposit)
     * and "-F" (fees). Deleting either leg deletes the whole transfer; a fee row is deleted alone.
     */
    private static List<String> relatedIds(String id) {
        if (id.endsWith("-W") || id.endsWith("-D")) {
            String base = id.substring(0, id.length() - 2);
            return List.of(base + "-W", base + "-D", base + "-F");
        }
        return List.of(id);
    }

    private Transaction findById(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM transactions WHERE id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapTransaction(rs) : null;
            }
        }
    }

    private List<Transaction> query(String sql, Object param) {
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Transaction tx = mapTransaction(rs);
                    if (tx != null) list.add(tx);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading transactions: " + e.getMessage());
        }
        return list;
    }

    private static void insert(Connection conn, Transaction t) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
            ps.setString(1, t.getTransactionId());
            ps.setString(2, t.getAccountId());
            ps.setString(3, Database.format(t.getDate()));
            ps.setBigDecimal(4, t.getAmount());
            ps.setString(5, t.getDescription());
            ps.setString(6, (t.getStatus() != null ? t.getStatus() : TransactionStatus.COMPLETED).name());
            ps.setString(7, t.getCategory() != null ? t.getCategory().name() : null);
            ps.setString(8, t.getNotes());
            ps.setString(9, t.hasTags() ? String.join(",", t.getTags()) : null);
            ps.setInt(10, t.isTransfer() ? 1 : 0);
            ps.setString(11, t.getToAccountId());
            ps.setBigDecimal(12, t.getTransferFee() != null ? t.getTransferFee() : BigDecimal.ZERO);
            ps.executeUpdate();
        }
    }

    /** Maps the current row of a "transactions" result set. Returns null for unreadable rows. */
    static Transaction mapTransaction(ResultSet rs) {
        try {
            LocalDateTime date = Database.parseDateTime(rs.getString("date"));
            if (date == null) date = LocalDateTime.now();

            TransactionStatus status;
            try {
                status = TransactionStatus.valueOf(rs.getString("status"));
            } catch (IllegalArgumentException | NullPointerException e) {
                status = TransactionStatus.COMPLETED;
            }

            BigDecimal amount = rs.getBigDecimal("amount");
            return new Transaction(
                    rs.getString("id"),
                    rs.getString("account_id"),
                    date,
                    amount != null ? amount : BigDecimal.ZERO,
                    rs.getString("description"),
                    status,
                    Category.fromString(rs.getString("category")),
                    Transaction.parseTags(rs.getString("tags")),
                    rs.getString("notes"),
                    rs.getInt("is_transfer") == 1,
                    rs.getString("to_account_id"),
                    rs.getBigDecimal("fees")
            );
        } catch (SQLException e) {
            System.err.println("Error mapping transaction: " + e.getMessage());
            return null;
        }
    }
}
