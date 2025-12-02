package com.nit.campus.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class SQLiteConnection {

    private static final String DB_URL =
        "jdbc:sqlite:C:/temp/campus.db?busy_timeout=5000&journal_mode=WAL";

    public static void initDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (Exception e) {
            e.printStackTrace();
        }

        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {

            stmt.execute("PRAGMA journal_mode=WAL;");
            stmt.execute("PRAGMA synchronous=NORMAL;");
            stmt.execute("PRAGMA busy_timeout=5000;");

            stmt.execute("CREATE TABLE IF NOT EXISTS lost_found (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "user_email TEXT NOT NULL, " +
                    "user_name TEXT NOT NULL, " +
                    "item_name TEXT NOT NULL, " +
                    "description TEXT, " +
                    "location TEXT, " +
                    "type TEXT NOT NULL, " +
                    "date TEXT NOT NULL, " +
                    "status TEXT DEFAULT 'open', " +
                    "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)");

            stmt.execute("CREATE TABLE IF NOT EXISTS tutoring_sessions (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "tutor_email TEXT NOT NULL, " +
                    "tutor_name TEXT NOT NULL, " +
                    "subject TEXT NOT NULL, " +
                    "description TEXT, " +
                    "availability TEXT, " +
                    "rate TEXT, " +
                    "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (Exception e) {
            throw new SQLException("SQLite JDBC not found", e);
        }

        Connection conn = DriverManager.getConnection(DB_URL);

        if (conn == null || conn.isClosed()) {
            throw new SQLException("Failed to open SQLite connection");
        }

        return conn;
    }
}
