package com.nit.campus.servlets;

import com.google.gson.Gson;
import com.nit.campus.database.Neo4jConnection;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.*;
// WITH is required between MERGE and MATCH (line 1, column 45 (offset: 44)) "MERGE (u:User {email: $email, name: $name}) MATCH (g:StudyGroup {name: $groupName}) MERGE (u)-[:MEMBER_OF]->(g)" ^
import static org.neo4j.driver.Values.parameters;

public class StudyGroupServlet extends HttpServlet {
    private Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        String action = req.getParameter("action");

        if ("groups".equals(action)) {
            getGroups(req, resp);
        } else if ("mygroups".equals(action)) {
            getMyGroups(req, resp);
        }
    }

    private void getGroups(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession httpSession = req.getSession(false);
        String userEmail = null;
        
        if (httpSession != null && httpSession.getAttribute("user") != null) {
            Map<String, String> user = (Map<String, String>) httpSession.getAttribute("user");
            userEmail = user.get("email");
        }
        
        try (Session session = Neo4jConnection.getSession()) {
            Result result;
            
            if (userEmail != null) {
                result = session.run(
                    "MATCH (g:StudyGroup) " +
                    "OPTIONAL MATCH (u:User)-[:MEMBER_OF]->(g) " +
                    "OPTIONAL MATCH (currentUser:User {email: $email})-[:MEMBER_OF]->(g) " +
                    "RETURN g.name as name, g.subject as subject, g.description as description, " +
                    "g.creator as creator, g.createdAt as createdAt, count(DISTINCT u) as memberCount, " +
                    "currentUser IS NOT NULL as isMember",
                    parameters("email", userEmail)
                );
            } else {
                result = session.run(
                    "MATCH (g:StudyGroup) " +
                    "OPTIONAL MATCH (u:User)-[:MEMBER_OF]->(g) " +
                    "RETURN g.name as name, g.subject as subject, g.description as description, " +
                    "g.creator as creator, g.createdAt as createdAt, count(u) as memberCount, " +
                    "false as isMember"
                );
            }

            List<Map<String, Object>> groups = new ArrayList<>();
            result.stream().forEach(record -> {
                Map<String, Object> group = new HashMap<>();
                group.put("name", record.get("name").asString());
                group.put("subject", record.get("subject").asString());
                group.put("description", record.get("description").asString());
                group.put("creator", record.get("creator").asString());
                group.put("createdAt", record.get("createdAt").asLong());
                group.put("memberCount", record.get("memberCount").asInt());
                group.put("isMember", record.get("isMember").asBoolean());
                groups.add(group);
            });

            resp.getWriter().write(gson.toJson(groups));
        }
    }

    private void getMyGroups(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession httpSession = req.getSession(false);
        
        if (httpSession == null || httpSession.getAttribute("user") == null) {
            resp.getWriter().write(gson.toJson(new ArrayList<>()));
            return;
        }

        Map<String, String> user = (Map<String, String>) httpSession.getAttribute("user");

        try (Session session = Neo4jConnection.getSession()) {
            Result result = session.run(
                "MATCH (u:User {email: $email})-[:MEMBER_OF]->(g:StudyGroup) " +
                "RETURN g.name as name, g.subject as subject, g.description as description",
                parameters("email", user.get("email"))
            );

            List<Map<String, Object>> groups = new ArrayList<>();
            result.stream().forEach(record -> {
                Map<String, Object> group = new HashMap<>();
                group.put("name", record.get("name").asString());
                group.put("subject", record.get("subject").asString());
                group.put("description", record.get("description").asString());
                groups.add(group);
            });

            resp.getWriter().write(gson.toJson(groups));
        }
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
        String action = (String) data.get("action");

        if ("create".equals(action)) {
            createGroup(user, data, response);
        } else if ("join".equals(action)) {
            joinGroup(user, data, response);
        }

        resp.getWriter().write(gson.toJson(response));
    }

    private void createGroup(Map<String, String> user, Map<String, Object> data, Map<String, Object> response) {
        try (Session session = Neo4jConnection.getSession()) {
            session.run(
                "MERGE (u:User {email: $email, name: $name}) " +
                "CREATE (g:StudyGroup {name: $groupName, subject: $subject, " +
                "description: $description, creator: $creator, createdAt: $createdAt}) " +
                "CREATE (u)-[:MEMBER_OF]->(g)",
                parameters("email", user.get("email"), "name", user.get("name"),
                          "groupName", data.get("name"), "subject", data.get("subject"),
                          "description", data.get("description"), "creator", user.get("name"),
                          "createdAt", System.currentTimeMillis())
            );

            response.put("success", true);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        }
    }

    private void joinGroup(Map<String, String> user, Map<String, Object> data, Map<String, Object> response) {
        try (Session session = Neo4jConnection.getSession()) {
            session.run(
    "MERGE (u:User {email: $email}) " +
    "SET u.name = $name " +
    "WITH u " +
    "MATCH (g:StudyGroup {name: $groupName}) " +
    "MERGE (u)-[:MEMBER_OF]->(g)",
    parameters(
        "email", user.get("email"),
        "name", user.get("name"),
        "groupName", data.get("groupName")
    )
);
            response.put("success", true);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        }
    }
}