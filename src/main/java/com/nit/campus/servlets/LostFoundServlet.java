package com.nit.campus.servlets;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.google.gson.Gson;
import com.nit.campus.database.SQLiteConnection;

public class LostFoundServlet extends HttpServlet {

    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        List<Map<String, Object>> items = new ArrayList<>();

        try (Connection conn = SQLiteConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM lost_found ORDER BY created_at DESC")) {

            while (rs.next()) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", rs.getInt("id"));
                item.put("userEmail", rs.getString("user_email"));
                item.put("userName", rs.getString("user_name"));
                item.put("itemName", rs.getString("item_name"));
                item.put("description", rs.getString("description"));
                item.put("location", rs.getString("location"));
                item.put("type", rs.getString("type"));
                item.put("date", rs.getString("date"));
                item.put("status", rs.getString("status"));
                item.put("createdAt", rs.getString("created_at"));
                items.add(item);
            }

        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(500);
        }

        resp.getWriter().write(gson.toJson(items));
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

        @SuppressWarnings("unchecked")
        Map<String, String> user = (Map<String, String>) session.getAttribute("user");
        Map<String, Object> data = gson.fromJson(req.getReader(), Map.class);

        try (Connection conn = SQLiteConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                 "INSERT INTO lost_found (user_email, user_name, item_name, description, location, type, date) " +
                 "VALUES (?, ?, ?, ?, ?, ?, ?)")) {

            pstmt.setString(1, user.get("email"));
            pstmt.setString(2, user.get("name"));
            pstmt.setString(3, (String) data.get("itemName"));
            pstmt.setString(4, (String) data.get("description"));
            pstmt.setString(5, (String) data.get("location"));
            pstmt.setString(6, (String) data.get("type"));
            pstmt.setString(7, (String) data.get("date"));

            pstmt.executeUpdate();
            response.put("success", true);
            response.put("message", "Item posted successfully");

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            e.printStackTrace();
        }

        resp.getWriter().write(gson.toJson(response));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");

        Map<String, Object> data = gson.fromJson(req.getReader(), Map.class);
        int id = ((Double) data.get("id")).intValue();

        Map<String, Object> response = new HashMap<>();

        try (Connection conn = SQLiteConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                 "UPDATE lost_found SET status = 'closed' WHERE id = ?")) {

            pstmt.setInt(1, id);
            int rows = pstmt.executeUpdate();

            response.put("success", rows > 0);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            e.printStackTrace();
        }

        resp.getWriter().write(gson.toJson(response));
    }
}