// File: src/main/java/com/nit/campus/listeners/DatabaseInitializer.java
package com.nit.campus.listeners;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

import com.nit.campus.database.SQLiteConnection;

@WebListener                     // This single annotation does everything
public class DatabaseInitializer implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println("Application starting → Initializing database...");
        SQLiteConnection.initDatabase();           // creates tables if they don't exist
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // Nothing to do for SQLite file-based database
    }
}