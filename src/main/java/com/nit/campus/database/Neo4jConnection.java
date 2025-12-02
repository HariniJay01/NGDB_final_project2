package com.nit.campus.database;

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
