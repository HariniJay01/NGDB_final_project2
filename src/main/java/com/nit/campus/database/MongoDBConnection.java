package com.nit.campus.database;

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
