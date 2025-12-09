package com.example.gestion;

import java.io.File;
import java.sql.*;

public class Database {

    private static final String DB_URL = "jdbc:sqlite:gestion.db"; // database file

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    /**
     * Initialize the database:
     * - Create the 'users' table if it doesn't exist
     * - Add missing columns if necessary
     * - Create default admin user if none exists
     */
    public static void initialize() {
        // Uncomment for development to start fresh
        // deleteDatabase();

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            // Create users table if it doesn't exist
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    password TEXT NOT NULL
                    -- 'role' column might be missing in old DBs
                );
            """);

            // Check if 'role' column exists
            boolean hasRole = false;
            try (ResultSet rs = stmt.executeQuery("PRAGMA table_info(users);")) {
                while (rs.next()) {
                    if ("role".equals(rs.getString("name"))) {
                        hasRole = true;
                        break;
                    }
                }
            }

            // Add 'role' column if missing
            if (!hasRole) {
                stmt.execute("ALTER TABLE users ADD COLUMN role TEXT NOT NULL DEFAULT 'User';");
                System.out.println("Added missing 'role' column.");
            }

            // Check if default admin exists
            try (PreparedStatement check = conn.prepareStatement(
                    "SELECT COUNT(*) AS total FROM users WHERE username = ?"
            )) {
                check.setString(1, "admin");
                ResultSet rs = check.executeQuery();
                if (!rs.next() || rs.getInt("total") == 0) {
                    // Insert default admin
                    try (PreparedStatement insert = conn.prepareStatement(
                            "INSERT INTO users(username, password, role) VALUES (?, ?, ?)"
                    )) {
                        insert.setString(1, "admin");
                        insert.setString(2, "admin123");
                        insert.setString(3, "Administrator");
                        insert.executeUpdate();
                        System.out.println("Default admin created.");
                    }
                }
            }

            System.out.println("Database initialized successfully!");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /** Optional: delete database file (development only) */
    public static void deleteDatabase() {
        File dbFile = new File("gestion.db");
        if (dbFile.exists()) {
            if (dbFile.delete()) {
                System.out.println("Old database deleted successfully.");
            } else {
                System.out.println("Failed to delete old database. Make sure no connection is open.");
            }
        }
    }
}
