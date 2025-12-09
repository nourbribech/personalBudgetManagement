package com.example.gestion;
import com.example.gestion.service.UserService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.fxml.FXMLLoader;

import com.example.gestion.Database;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;


public class Launcher extends Application {
    @Override
    public void start(Stage stage) {
        // Initialize database (create file + tables if missing)
        Database.initialize();
        UserService.createFirstUserIfNotExists();

        try (Connection conn = Database.getConnection();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT COUNT(*) as total FROM users")) {

            if (rs.next() && rs.getInt("total") == 0) {
                UserService.addUser("admin", "admin123", "Administrator");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        // Load your main UI (e.g., ViewAccounts or ViewBudgets)
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/gestion/Login.fxml"));
        Scene scene;
        try {
            scene = new Scene(loader.load());
            stage.setScene(scene);
            stage.setTitle("Gestion");
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public static void main(String[] args) {
        Application.launch(Launcher.class, args);
    }
}
