#!/usr/bin/env python3
"""
Creates all Java source files for NIT Trichy Campus Community
Run this inside the campus-community directory
Usage: python create_java_files.py
"""

import os

def create_file(path, content):
    """Create a file with given content"""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(content)
    print(f"✓ Created: {path}")

# Check if we're in the right directory
if not os.path.exists('src'):
    print("ERROR: Please run this script from inside the campus-community directory")
    print("Current directory:", os.getcwd())
    exit(1)

print("Creating all Java files...")
print("=" * 60)

# ============================================
# Main.java
# ============================================
create_file('src/main/java/com/nit/campus/Main.java', '''package com.nit.campus;

import com.nit.campus.database.MongoDBConnection;
import com.nit.campus.database.Neo4jConnection;
import com.nit.campus.database.SQLiteConnection;
import com.nit.campus.servlets.*;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.DefaultServlet;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;

public class Main {
    public static void main(String[] args) throws Exception {
        // Initialize databases
        MongoDBConnection.init();
        Neo4jConnection.init();
        SQLiteConnection.init();

        // Create Jetty server on port 8080
        Server server = new Server(8080);

        // Configure servlet context
        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.SESSIONS);
        context.setContextPath("/");
        server.setHandler(context);

        // Set resource base for static files
        context.setResourceBase("./webapp");

        // Add servlets
        context.addServlet(new ServletHolder(new AuthServlet()), "/api/auth/*");
        context.addServlet(new ServletHolder(new RideServlet()), "/api/rides/*");
        context.addServlet(new ServletHolder(new BookServlet()), "/api/books/*");
        context.addServlet(new ServletHolder(new StudyGroupServlet()), "/api/studygroups/*");
        context.addServlet(new ServletHolder(new LostFoundServlet()), "/api/lostfound/*");
        context.addServlet(new ServletHolder(new TutoringServlet()), "/api/tutoring/*");

        // Default servlet for static content
        ServletHolder defaultServlet = new ServletHolder("default", DefaultServlet.class);
        defaultServlet.setInitParameter("dirAllowed", "true");
        context.addServlet(defaultServlet, "/");

        // Start server
        server.start();
        System.out.println("Server started at http://localhost:8080");
        System.out.println("Press Ctrl+C to stop");
        server.join();
    }
}
''')

# ============================================
# MongoDBConnection.java
# ============================================
create_file('src/main/java/com/nit/campus/database/MongoDBConnection.java', '''package com.nit.campus.database;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoCollection;
import org.bson.Document;

public class MongoDBConnection {
    private static MongoClient mongoClient;
    private static MongoDatabase database;

    public static void init() {
        try {
            // Connect to local MongoDB (default port 27017)
            mongoClient = MongoClients.create("mongodb://localhost:27017");
            database = mongoClient.getDatabase("nit_campus");
            System.out.println("MongoDB connected successfully");
            
            // Create indexes for better performance
            database.getCollection("users").createIndex(new Document("email", 1));
            database.getCollection("rides").createIndex(new Document("date", -1));
            database.getCollection("books").createIndex(new Document("createdAt", -1));
        } catch (Exception e) {
            System.err.println("MongoDB connection failed: " + e.getMessage());
        }
    }

    public static MongoCollection<Document> getCollection(String collectionName) {
        return database.getCollection(collectionName);
    }

    public static void close() {
        if (mongoClient != null) {
            mongoClient.close();
        }
    }
}
''')

# ============================================
# Neo4jConnection.java
# ============================================
create_file('src/main/java/com/nit/campus/database/Neo4jConnection.java', '''package com.nit.campus.database;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Session;

public class Neo4jConnection {
    private static Driver driver;

    public static void init() {
        try {
            // Connect to local Neo4j (default bolt://localhost:7687)
            // Default credentials: neo4j/password
            driver = GraphDatabase.driver("bolt://localhost:7687", 
                    AuthTokens.basic("neo4j", "password"));
            System.out.println("Neo4j connected successfully");
            
            // Create constraints
            try (Session session = driver.session()) {
                session.run("CREATE CONSTRAINT user_email IF NOT EXISTS " +
                           "FOR (u:User) REQUIRE u.email IS UNIQUE");
            }
        } catch (Exception e) {
            System.err.println("Neo4j connection failed: " + e.getMessage());
        }
    }

    public static Session getSession() {
        return driver.session();
    }

    public static void close() {
        if (driver != null) {
            driver.close();
        }
    }
}
''')

# ============================================
# SQLiteConnection.java
# ============================================
create_file('src/main/java/com/nit/campus/database/SQLiteConnection.java', '''package com.nit.campus.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class SQLiteConnection {
    private static Connection connection;

    public static void init() {
        try {
            // Create SQLite database file
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:campus.db");
            System.out.println("SQLite connected successfully");
            
            createTables();
        } catch (Exception e) {
            System.err.println("SQLite connection failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void createTables() {
        try (Statement stmt = connection.createStatement()) {
            // Lost and Found table
            stmt.execute(
                "CREATE TABLE IF NOT EXISTS lost_found (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_email TEXT NOT NULL, " +
                "user_name TEXT NOT NULL, " +
                "item_name TEXT NOT NULL, " +
                "description TEXT, " +
                "location TEXT, " +
                "type TEXT NOT NULL, " +
                "date TEXT NOT NULL, " +
                "status TEXT DEFAULT 'open', " +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)"
            );

            // Tutoring sessions table
            stmt.execute(
                "CREATE TABLE IF NOT EXISTS tutoring_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "tutor_email TEXT NOT NULL, " +
                "tutor_name TEXT NOT NULL, " +
                "subject TEXT NOT NULL, " +
                "description TEXT, " +
                "availability TEXT, " +
                "rate TEXT, " +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)"
            );

            System.out.println("SQLite tables created successfully");
        } catch (Exception e) {
            System.err.println("Failed to create SQLite tables: " + e.getMessage());
        }
    }

    public static Connection getConnection() {
        return connection;
    }

    public static void close() {
        try {
            if (connection != null) {
                connection.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
''')

print("\n" + "=" * 60)
print("✅ All Java files created successfully!")
print("=" * 60)
print("\nFiles created:")
print("  ✓ Main.java")
print("  ✓ MongoDBConnection.java")
print("  ✓ Neo4jConnection.java")
print("  ✓ SQLiteConnection.java")
print("\nNote: Servlet files are too large for this script.")
print("Please copy them from the Claude artifacts above or use the manual method.")
print("\nNext step: Copy servlet files manually or run:")
print("  python create_servlets.py")
