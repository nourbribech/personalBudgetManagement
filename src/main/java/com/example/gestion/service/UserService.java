package com.example.gestion.service;

import com.example.gestion.Database;
import com.example.gestion.PasswordUtils;
import com.example.gestion.User.User;
import com.example.gestion.User.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class UserService {

    public static final int MIN_PASSWORD_LENGTH = 4;

    private UserService() {}

    /** Returns the user if the credentials are valid, null otherwise. */
    public static User login(String username, String password) {
        if (isBlank(username) || isBlank(password)) {
            return null;
        }
        String sql = "SELECT id, username, password, role, created_at FROM users WHERE username = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && rs.getString("password").equals(PasswordUtils.hash(password))) {
                    return mapUser(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Login error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Creates a user. Returns false if the data is invalid or the username is taken.
     * Kept for compatibility with the test data loader; prefer {@link #register}.
     */
    public static boolean addUser(String username, String password, String role) {
        try {
            register(username, password, UserRole.fromString(role));
            return true;
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            return false;
        }
    }

    /** Creates a user, throwing {@link IllegalArgumentException} with a user-facing message on error. */
    public static void register(String username, String password, UserRole role) {
        if (isBlank(username)) {
            throw new IllegalArgumentException("Le nom d'utilisateur est obligatoire.");
        }
        if (!username.trim().matches("[A-Za-z0-9._-]{3,30}")) {
            throw new IllegalArgumentException(
                    "Le nom d'utilisateur doit contenir 3 à 30 caractères (lettres, chiffres, . _ -).");
        }
        validatePassword(password);
        if (getUserByUsername(username) != null) {
            throw new IllegalArgumentException("Le nom d'utilisateur « " + username.trim() + " » est déjà utilisé.");
        }
        String sql = "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username.trim());
            stmt.setString(2, PasswordUtils.hash(password));
            stmt.setString(3, (role != null ? role : UserRole.USER).name());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalArgumentException("Impossible de créer l'utilisateur : " + e.getMessage(), e);
        }
    }

    public static User getUserByUsername(String username) {
        if (isBlank(username)) {
            return null;
        }
        String sql = "SELECT id, username, password, role, created_at FROM users WHERE username = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error getting user '" + username + "': " + e.getMessage());
        }
        return null;
    }

    public static List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT id, username, password, role, created_at FROM users ORDER BY username";
        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                users.add(mapUser(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error listing users: " + e.getMessage());
        }
        return users;
    }

    /** Changes a password after checking the old one. */
    public static void changePassword(User user, String oldPassword, String newPassword) {
        if (login(user.getUsername(), oldPassword) == null) {
            throw new IllegalArgumentException("L'ancien mot de passe est incorrect.");
        }
        if (oldPassword.equals(newPassword)) {
            throw new IllegalArgumentException("Le nouveau mot de passe doit être différent de l'ancien.");
        }
        resetPassword(user.getId(), newPassword);
    }

    /** Sets a new password without checking the old one (administrator action). */
    public static void resetPassword(int userId, String newPassword) {
        validatePassword(newPassword);
        executeUpdate("UPDATE users SET password = ? WHERE id = ?", PasswordUtils.hash(newPassword), userId);
    }

    public static void updateRole(int userId, UserRole role) {
        executeUpdate("UPDATE users SET role = ? WHERE id = ?", role.name(), userId);
    }

    /** Deletes a user and, through ON DELETE CASCADE, their accounts, transactions and budgets. */
    public static void deleteUser(int userId) {
        executeUpdate("DELETE FROM users WHERE id = ?", userId);
    }

    public static long countAdmins() {
        return getAllUsers().stream().filter(User::isAdmin).count();
    }

    public static void printAllUsers() {
        System.out.println("\nUsers in database:");
        for (User u : getAllUsers()) {
            System.out.printf("%-3d | %-15s | %s%n", u.getId(), u.getUsername(), u.getRole().name());
        }
        System.out.println();
    }

    // ------------------------------------------------------------------ helpers

    private static void validatePassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins " + MIN_PASSWORD_LENGTH + " caractères.");
        }
    }

    private static void executeUpdate(String sql, Object... params) {
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur base de données : " + e.getMessage(), e);
        }
    }

    private static User mapUser(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("password"),
                UserRole.fromString(rs.getString("role")),
                utcToLocal(Database.parseDateTime(rs.getString("created_at")))
        );
    }

    /** SQLite's CURRENT_TIMESTAMP is in UTC. */
    private static java.time.LocalDateTime utcToLocal(java.time.LocalDateTime utc) {
        if (utc == null) return null;
        return utc.atZone(java.time.ZoneOffset.UTC).withZoneSameInstant(java.time.ZoneId.systemDefault()).toLocalDateTime();
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
