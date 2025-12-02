package com.nit.campus.servlets;

import com.google.gson.Gson;
import com.mongodb.client.MongoCollection;
import com.nit.campus.database.MongoDBConnection;
import org.bson.Document;
import org.bson.types.ObjectId;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.*;

public class ChatServlet extends HttpServlet {
    private Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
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
        String action = req.getParameter("action");

        if ("conversations".equals(action)) {
            getConversations(user, resp);
        } else if ("messages".equals(action)) {
            String otherEmail = req.getParameter("with");
            getMessages(user, otherEmail, resp);
        } else if ("users".equals(action)) {
            getAllUsers(user, resp);
        } else if ("unread".equals(action)) {
            getUnreadCount(user, resp);
        }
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

        String action = (String) data.get("action");
        if ("send".equals(action)) {
            sendMessage(user, data, response);
        } else if ("markRead".equals(action)) {
            markAsRead(user, data, response);
        }

        resp.getWriter().write(gson.toJson(response));
    }

    private void getConversations(Map<String, String> user, HttpServletResponse resp) throws IOException {
        MongoCollection<Document> messages = MongoDBConnection.getCollection("messages");
        
        // Get all unique conversation partners
        Set<String> partners = new HashSet<>();
        Map<String, Document> lastMessages = new HashMap<>();
        Map<String, Integer> unreadCounts = new HashMap<>();

        // Find messages where user is sender or receiver
        for (Document doc : messages.find()) {
            String from = doc.getString("fromEmail");
            String to = doc.getString("toEmail");
            String partner = null;

            if (from.equals(user.get("email"))) {
                partner = to;
            } else if (to.equals(user.get("email"))) {
                partner = from;
                // Count unread messages
                if (!doc.getBoolean("read", false)) {
                    unreadCounts.put(partner, unreadCounts.getOrDefault(partner, 0) + 1);
                }
            }

            if (partner != null) {
                partners.add(partner);
                // Keep track of last message per conversation
                if (!lastMessages.containsKey(partner) || 
                    doc.getLong("timestamp") > lastMessages.get(partner).getLong("timestamp")) {
                    lastMessages.put(partner, doc);
                }
            }
        }

        // Build conversation list
        List<Map<String, Object>> conversations = new ArrayList<>();
        MongoCollection<Document> users = MongoDBConnection.getCollection("users");

        for (String partnerEmail : partners) {
            Document partnerDoc = users.find(new Document("email", partnerEmail)).first();
            Document lastMsg = lastMessages.get(partnerEmail);

            Map<String, Object> conv = new HashMap<>();
            conv.put("email", partnerEmail);
            conv.put("name", partnerDoc != null ? partnerDoc.getString("name") : partnerEmail);
            conv.put("lastMessage", lastMsg.getString("message"));
            conv.put("timestamp", lastMsg.getLong("timestamp"));
            conv.put("unreadCount", unreadCounts.getOrDefault(partnerEmail, 0));
            conversations.add(conv);
        }

        // Sort by timestamp (most recent first)
        conversations.sort((a, b) -> Long.compare((Long)b.get("timestamp"), (Long)a.get("timestamp")));

        resp.getWriter().write(gson.toJson(conversations));
    }

    private void getMessages(Map<String, String> user, String otherEmail, HttpServletResponse resp) throws IOException {
        MongoCollection<Document> messages = MongoDBConnection.getCollection("messages");
        
        List<Map<String, Object>> messageList = new ArrayList<>();
        
        // Find all messages between these two users
        Document query = new Document("$or", Arrays.asList(
            new Document("fromEmail", user.get("email")).append("toEmail", otherEmail),
            new Document("fromEmail", otherEmail).append("toEmail", user.get("email"))
        ));

        for (Document doc : messages.find(query).sort(new Document("timestamp", 1))) {
            Map<String, Object> msg = new HashMap<>();
            msg.put("id", doc.getObjectId("_id").toString());
            msg.put("fromEmail", doc.getString("fromEmail"));
            msg.put("fromName", doc.getString("fromName"));
            msg.put("toEmail", doc.getString("toEmail"));
            msg.put("toName", doc.getString("toName"));
            msg.put("message", doc.getString("message"));
            msg.put("timestamp", doc.getLong("timestamp"));
            msg.put("read", doc.getBoolean("read", false));
            messageList.add(msg);
        }

        resp.getWriter().write(gson.toJson(messageList));
    }

    private void getAllUsers(Map<String, String> currentUser, HttpServletResponse resp) throws IOException {
        MongoCollection<Document> users = MongoDBConnection.getCollection("users");
        
        List<Map<String, Object>> userList = new ArrayList<>();
        
        for (Document doc : users.find()) {
            String email = doc.getString("email");
            // Don't include current user
            if (!email.equals(currentUser.get("email"))) {
                Map<String, Object> userInfo = new HashMap<>();
                userInfo.put("email", email);
                userInfo.put("name", doc.getString("name"));
                userInfo.put("role", doc.getString("role"));
                userList.add(userInfo);
            }
        }

        // Sort by name
        userList.sort((a, b) -> ((String)a.get("name")).compareTo((String)b.get("name")));

        resp.getWriter().write(gson.toJson(userList));
    }

    private void getUnreadCount(Map<String, String> user, HttpServletResponse resp) throws IOException {
        MongoCollection<Document> messages = MongoDBConnection.getCollection("messages");
        
        Document query = new Document("toEmail", user.get("email"))
                        .append("read", false);
        
        long count = messages.countDocuments(query);
        
        Map<String, Object> response = new HashMap<>();
        response.put("count", count);
        resp.getWriter().write(gson.toJson(response));
    }

    private void sendMessage(Map<String, String> user, Map<String, Object> data, Map<String, Object> response) {
        MongoCollection<Document> messages = MongoDBConnection.getCollection("messages");
        MongoCollection<Document> users = MongoDBConnection.getCollection("users");

        String toEmail = (String) data.get("toEmail");
        String messageText = (String) data.get("message");

        // Get recipient name
        Document recipient = users.find(new Document("email", toEmail)).first();
        String toName = recipient != null ? recipient.getString("name") : toEmail;

        Document message = new Document("fromEmail", user.get("email"))
                .append("fromName", user.get("name"))
                .append("toEmail", toEmail)
                .append("toName", toName)
                .append("message", messageText)
                .append("timestamp", System.currentTimeMillis())
                .append("read", false);

        messages.insertOne(message);

        response.put("success", true);
        response.put("id", message.getObjectId("_id").toString());
    }

    private void markAsRead(Map<String, String> user, Map<String, Object> data, Map<String, Object> response) {
        MongoCollection<Document> messages = MongoDBConnection.getCollection("messages");
        
        String otherEmail = (String) data.get("otherEmail");
        
        // Mark all messages from otherEmail to current user as read
        Document query = new Document("fromEmail", otherEmail)
                        .append("toEmail", user.get("email"))
                        .append("read", false);
        
        Document update = new Document("$set", new Document("read", true));
        
        messages.updateMany(query, update);
        
        response.put("success", true);
    }
}