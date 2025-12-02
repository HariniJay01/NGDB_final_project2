package com.nit.campus.servlets;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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

public class TutoringServlet extends HttpServlet {
    private Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        
        List<Map<String, Object>> sessions = new ArrayList<>();
        
        try (Connection conn =  SQLiteConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                 "SELECT * FROM tutoring_sessions ORDER BY created_at DESC")) {
            
            while (rs.next()) {
                Map<String, Object> session = new HashMap<>();
                session.put("id", rs.getInt("id"));
                session.put("tutorEmail", rs.getString("tutor_email"));
                session.put("tutorName", rs.getString("tutor_name"));
                session.put("subject", rs.getString("subject"));
                session.put("description", rs.getString("description"));
                session.put("availability", rs.getString("availability"));
                session.put("rate", rs.getString("rate"));
                session.put("createdAt", rs.getString("created_at"));
                sessions.add(session);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        resp.getWriter().write(gson.toJson(sessions));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        HttpSession httpSession = req.getSession(false);
        
        Map<String, Object> response = new HashMap<>();
        if (httpSession == null || httpSession.getAttribute("user") == null) {
            response.put("success", false);
            response.put("message", "Not logged in");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

        Map<String, String> user = (Map<String, String>) httpSession.getAttribute("user");
        Map<String, Object> data = gson.fromJson(req.getReader(), Map.class);

        try (Connection conn = SQLiteConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                 "INSERT INTO tutoring_sessions (tutor_email, tutor_name, subject, description, " +
                 "availability, rate) VALUES (?, ?, ?, ?, ?, ?)")) {
            
            pstmt.setString(1, user.get("email"));
            pstmt.setString(2, user.get("name"));
            pstmt.setString(3, (String) data.get("subject"));
            pstmt.setString(4, (String) data.get("description"));
            pstmt.setString(5, (String) data.get("availability"));
            pstmt.setString(6, (String) data.get("rate"));
            
            pstmt.executeUpdate();
            response.put("success", true);
        } catch (SQLException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            e.printStackTrace();
        }

        resp.getWriter().write(gson.toJson(response));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        HttpSession httpSession = req.getSession(false);
        
        Map<String, Object> response = new HashMap<>();
        if (httpSession == null || httpSession.getAttribute("user") == null) {
            response.put("success", false);
            response.put("message", "Not logged in");
            resp.getWriter().write(gson.toJson(response));
            return;
        }

        int id = Integer.parseInt(req.getParameter("id"));
        Map<String, String> user = (Map<String, String>) httpSession.getAttribute("user");

        try (Connection conn = SQLiteConnection.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(
                 "SELECT tutor_email FROM tutoring_sessions WHERE id = ?")) {
            
            checkStmt.setInt(1, id);
            ResultSet rs = checkStmt.executeQuery();
            
            if (rs.next() && rs.getString("tutor_email").equals(user.get("email"))) {
                try (PreparedStatement deleteStmt = conn.prepareStatement(
                     "DELETE FROM tutoring_sessions WHERE id = ?")) {
                    deleteStmt.setInt(1, id);
                    deleteStmt.executeUpdate();
                    response.put("success", true);
                }
            } else {
                response.put("success", false);
                response.put("message", "Cannot delete this session");
            }
        } catch (SQLException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        }

        resp.getWriter().write(gson.toJson(response));
    }
}