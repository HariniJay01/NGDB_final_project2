package com.nit.campus.servlets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.bson.Document;
import org.bson.types.ObjectId;

import com.google.gson.Gson;
import com.mongodb.client.MongoCollection;
import com.nit.campus.database.MongoDBConnection;

public class BookServlet extends HttpServlet {
    private Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        MongoCollection<Document> books = MongoDBConnection.getCollection("books");

        List<Map<String, Object>> bookList = new ArrayList<>();
        for (Document doc : books.find().sort(new Document("createdAt", -1))) {
            Map<String, Object> book = new HashMap<>();
            book.put("id", doc.getObjectId("_id").toString());
            book.put("userEmail", doc.getString("userEmail"));
            book.put("userName", doc.getString("userName"));
            book.put("title", doc.getString("title"));
            book.put("author", doc.getString("author"));
            book.put("condition", doc.getString("condition"));
            book.put("price", doc.getString("price"));
            book.put("description", doc.getString("description"));
            book.put("contact", doc.getString("contact"));
            book.put("createdAt", doc.getLong("createdAt"));
            bookList.add(book);
        }

        resp.getWriter().write(gson.toJson(bookList));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        HttpSession session = req.getSession(false);
        
        Map<String, Object> response = new HashMap<>();
        if (session == null || session.getAttribute("user") == null) {
            response.put("success", false);
            response.put("message", "Not logged in");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

        Map<String, String> user = (Map<String, String>) session.getAttribute("user");
        Map<String, Object> data = gson.fromJson(req.getReader(), Map.class);

        MongoCollection<Document> books = MongoDBConnection.getCollection("books");
        Document book = new Document("userEmail", user.get("email"))
                .append("userName", user.get("name"))
                .append("title", data.get("title"))
                .append("author", data.get("author"))
                .append("condition", data.get("condition"))
                .append("price", data.get("price"))
                .append("description", data.get("description"))
                .append("contact", data.get("contact"))
                .append("createdAt", System.currentTimeMillis());

        books.insertOne(book);

        response.put("success", true);
        response.put("id", book.getObjectId("_id").toString());
        resp.getWriter().write(gson.toJson(response));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        HttpSession session = req.getSession(false);
        
        Map<String, Object> response = new HashMap<>();
        if (session == null || session.getAttribute("user") == null) {
            response.put("success", false);
            response.put("message", "Not logged in");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

        String id = req.getParameter("id");
        Map<String, String> user = (Map<String, String>) session.getAttribute("user");

        MongoCollection<Document> books = MongoDBConnection.getCollection("books");
        Document book = books.find(new Document("_id", new ObjectId(id))).first();

        if (book != null && book.getString("userEmail").equals(user.get("email"))) {
            books.deleteOne(new Document("_id", new ObjectId(id)));
            response.put("success", true);
        } else {
            response.put("success", false);
            response.put("message", "Cannot delete this book");
        }

        resp.getWriter().write(gson.toJson(response));
    }
}