package com.labsystem.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    public static Connection getConnection() throws SQLException {
        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");

        if (url == null || user == null) {
            throw new IllegalStateException(
                "Missing DB_URL or DB_USER environment variables."
            );
        }

        if (password == null) {
            password = "";
        }

        return DriverManager.getConnection(url, user, password);
    }
}