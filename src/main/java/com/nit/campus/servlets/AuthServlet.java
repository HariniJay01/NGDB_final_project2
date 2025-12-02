package com.nit.campus.servlets;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.bson.Document;
import org.mindrot.jbcrypt.BCrypt;

import com.google.gson.Gson;
import com.mongodb.client.MongoCollection;
import com.nit.campus.database.MongoDBConnection;

public class AuthServlet extends HttpServlet {
    private Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        String path = req.getPathInfo();

        if ("/register".equals(path)) {
            handleRegister(req, resp);
        } else if ("/login".equals(path)) {
            handleLogin(req, resp);
        } else if ("/logout".equals(path)) {
            handleLogout(req, resp);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        String path = req.getPathInfo();

        if ("/check".equals(path)) {
            HttpSession session = req.getSession(false);
            Map<String, Object> response = new HashMap<>();
            
            if (session != null && session.getAttribute("user") != null) {
                response.put("loggedIn", true);
                response.put("user", session.getAttribute("user"));
            } else {
                response.put("loggedIn", false);
            }
            
            resp.getWriter().write(gson.toJson(response));
        }
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> data = gson.fromJson(req.getReader(), Map.class);
        String email = data.get("email");
        String password = data.get("password");
        String name = data.get("name");
        String role = data.get("role");

        Map<String, Object> response = new HashMap<>();

        // Validate NIT Trichy email
        if (!email.endsWith("@nitt.edu")) {
            response.put("success", false);
            response.put("message", "Please use your NIT Trichy email (@nitt.edu)");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

        MongoCollection<Document> users = MongoDBConnection.getCollection("users");

        // Check if user exists
        Document existing = users.find(new Document("email", email)).first();
        if (existing != null) {
            response.put("success", false);
            response.put("message", "Email already registered");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

        // Hash password and save user
        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());
        Document user = new Document("email", email)
                .append("password", hashedPassword)
                .append("name", name)
                .append("role", role)
                .append("createdAt", System.currentTimeMillis());

        users.insertOne(user);

        response.put("success", true);
        response.put("message", "Registration successful");
        resp.getWriter().write(gson.toJson(response));
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> data = gson.fromJson(req.getReader(), Map.class);
        String email = data.get("email");
        String password = data.get("password");

        Map<String, Object> response = new HashMap<>();
        MongoCollection<Document> users = MongoDBConnection.getCollection("users");

        Document user = users.find(new Document("email", email)).first();

        if (user == null || !BCrypt.checkpw(password, user.getString("password"))) {
            response.put("success", false);
            response.put("message", "Invalid email or password");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

        // Create session
        HttpSession session = req.getSession(true);
        Map<String, String> userData = new HashMap<>();
        userData.put("email", user.getString("email"));
        userData.put("name", user.getString("name"));
        userData.put("role", user.getString("role"));
        session.setAttribute("user", userData);

        response.put("success", true);
        response.put("user", userData);
        resp.getWriter().write(gson.toJson(response));
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        resp.getWriter().write(gson.toJson(response));
    }
}