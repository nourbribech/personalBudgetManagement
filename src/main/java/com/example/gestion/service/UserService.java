package com.example.gestion.service;

import com.example.gestion.User.User;

import com.example.gestion.Database;
import com.example.gestion.User.UserRole;

import java.sql.*;

public class UserService {

    public static void createFirstUserIfNotExists() {
        try (Connection conn = Database.getConnection();
             PreparedStatement check = conn.prepareStatement("SELECT COUNT(*) AS total FROM users")) {

            ResultSet rs = check.executeQuery();
            if (rs.next() && rs.getInt("total") == 0) {
                addUser("admin", "admin123", "Administrator");
                System.out.println("Default admin created.");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void addUser(String username, String password, String role) {
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO users(username, password, role) VALUES (?, ?, ?)"
             )) {

            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setString(3, role);
            stmt.executeUpdate();

            System.out.println("User added: " + username);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }


    public static boolean validateLogin(String username, String password) {
        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT password FROM users WHERE username = ?"
             )) {

            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getString("password").equals(password);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }
    public static User getUserByUsername(String username) {
        String sql = "SELECT id, username, password, role FROM users WHERE username = ?";

        try (Connection conn = Database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int id = rs.getInt("id");
                String uname = rs.getString("username");
                String password = rs.getString("password");
                String role = rs.getString("role");
                UserRole role1= UserRole.valueOf(role.toUpperCase()); // convert String to enum
                return new User(id, uname, password, role1);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null; // user not found
    }
}
