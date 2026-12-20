package com.example.gestion;

import java.io.File;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * SQLite access point: connection factory, schema creation and lightweight migrations.
 */
public final class Database {
    private static final String DB_FILE = "gestion.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_FILE;

    private Database() {}

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(DB_URL);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            stmt.execute("PRAGMA busy_timeout = 5000");
        }
        return conn;
    }

    /**
     * Deletes the database file and recreates an empty schema (used by the test data loader).
     */
    public static void initialize() {
        File dbFile = new File(DB_FILE);
        if (dbFile.exists() && !dbFile.delete()) {
            System.err.println("WARNING: could not delete old database, reusing it.");
        }
        initializeSafe();
    }

    /**
     * Creates missing tables/columns without touching existing data.
     */
    public static void initializeSafe() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    password TEXT NOT NULL,
                    role TEXT NOT NULL DEFAULT 'USER',
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS accounts (
                    id TEXT PRIMARY KEY,
                    user_id INTEGER NOT NULL,
                    name TEXT NOT NULL,
                    type TEXT NOT NULL,
                    currency TEXT NOT NULL,
                    balance REAL NOT NULL DEFAULT 0.0,
                    status TEXT DEFAULT 'ACTIVE',
                    creation_date TEXT,
                    overdraft REAL DEFAULT 0.0,
                    monthly_fee REAL DEFAULT 0.0,
                    interest_rate REAL DEFAULT 0.02,
                    minimum_balance REAL DEFAULT 0.0,
                    withdrawal_limit INTEGER DEFAULT 3,
                    goal_contribution_rate REAL DEFAULT 0.0,
                    budget_alert_threshold REAL DEFAULT 100.0,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS transactions (
                    id TEXT PRIMARY KEY,
                    account_id TEXT NOT NULL,
                    date TEXT NOT NULL,
                    amount REAL NOT NULL,
                    description TEXT,
                    status TEXT NOT NULL DEFAULT 'PENDING',
                    category TEXT,
                    notes TEXT,
                    tags TEXT,
                    is_transfer INTEGER DEFAULT 0,
                    to_account_id TEXT,
                    fees REAL DEFAULT 0.0,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS budgets (
                    id TEXT PRIMARY KEY,
                    user_id INTEGER,
                    name TEXT NOT NULL,
                    description TEXT,
                    period TEXT,
                    start_date TEXT,
                    end_date TEXT,
                    total_income REAL DEFAULT 0.0,
                    savings_target REAL DEFAULT 0.0,
                    status TEXT DEFAULT 'ACTIVE',
                    linked_accounts TEXT,
                    allow_over_budget INTEGER DEFAULT 0,
                    auto_adjust_categories INTEGER DEFAULT 0,
                    rollover_surplus INTEGER DEFAULT 0,
                    alert_threshold REAL DEFAULT 0.0,
                    grace_period_days INTEGER DEFAULT 0,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                )
            """);

            // Columns added after the first versions of the schema
            addColumnIfMissing(conn, "accounts", "withdrawal_limit", "INTEGER DEFAULT 3");
            addColumnIfMissing(conn, "accounts", "goal_contribution_rate", "REAL DEFAULT 0.0");
            addColumnIfMissing(conn, "accounts", "budget_alert_threshold", "REAL DEFAULT 100.0");
            addColumnIfMissing(conn, "transactions", "tags", "TEXT");
            addColumnIfMissing(conn, "budgets", "user_id", "INTEGER");

            seedDefaultAdmin(conn);

        } catch (SQLException e) {
            System.err.println("Database initialization failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void addColumnIfMissing(Connection conn, String table, String column, String definition)
            throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getColumns(null, null, table, column)) {
            if (rs.next()) {
                return;
            }
        }
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    /** Guarantees the application is usable on a fresh database: creates admin/admin123. */
    private static void seedDefaultAdmin(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }
        try (var ps = conn.prepareStatement("INSERT INTO users (username, password, role) VALUES (?, ?, ?)")) {
            ps.setString(1, "admin");
            ps.setString(2, PasswordUtils.hash("admin123"));
            ps.setString(3, "ADMIN");
            ps.executeUpdate();
        }
    }

    // ---------------------------------------------------------------- date helpers

    private static final DateTimeFormatter[] DATE_TIME_FORMATS = {
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss[.SSS][.SS][.S]"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm[:ss]")
    };

    /** Formats a date-time the way it is stored in the database (ISO-8601). */
    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    /**
     * Parses a stored date-time. Accepts ISO strings, "yyyy-MM-dd HH:mm:ss", plain dates and
     * epoch milliseconds (older versions of the app stored timestamps that way).
     */
    public static LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.trim();
        if (v.matches("-?\\d{9,}")) {
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(Long.parseLong(v)), ZoneId.systemDefault());
        }
        for (DateTimeFormatter f : DATE_TIME_FORMATS) {
            try {
                return LocalDateTime.parse(v, f);
            } catch (DateTimeParseException ignored) {
                // try next format
            }
        }
        try {
            return LocalDate.parse(v).atStartOfDay();
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    public static LocalDate parseDate(String value) {
        LocalDateTime dt = parseDateTime(value);
        return dt == null ? null : dt.toLocalDate();
    }
}
