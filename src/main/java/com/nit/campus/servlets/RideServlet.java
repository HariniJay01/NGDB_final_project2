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

public class RideServlet extends HttpServlet {
    private Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        MongoCollection<Document> rides = MongoDBConnection.getCollection("rides");

        List<Map<String, Object>> rideList = new ArrayList<>();
        for (Document doc : rides.find().sort(new Document("createdAt", -1))) {
            Map<String, Object> ride = new HashMap<>();
            ride.put("id", doc.getObjectId("_id").toString());
            ride.put("userEmail", doc.getString("userEmail"));
            ride.put("userName", doc.getString("userName"));
            ride.put("from", doc.getString("from"));
            ride.put("to", doc.getString("to"));
            ride.put("date", doc.getString("date"));
            ride.put("time", doc.getString("time"));
            ride.put("seats", doc.getInteger("seats"));
            ride.put("contact", doc.getString("contact"));
            ride.put("createdAt", doc.getLong("createdAt"));
            rideList.add(ride);
        }

        resp.getWriter().write(gson.toJson(rideList));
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

        MongoCollection<Document> rides = MongoDBConnection.getCollection("rides");
        Document ride = new Document("userEmail", user.get("email"))
                .append("userName", user.get("name"))
                .append("from", data.get("from"))
                .append("to", data.get("to"))
                .append("date", data.get("date"))
                .append("time", data.get("time"))
                .append("seats", ((Double) data.get("seats")).intValue())
                .append("contact", data.get("contact"))
                .append("createdAt", System.currentTimeMillis());

        rides.insertOne(ride);

        response.put("success", true);
        response.put("id", ride.getObjectId("_id").toString());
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

        MongoCollection<Document> rides = MongoDBConnection.getCollection("rides");
        Document ride = rides.find(new Document("_id", new ObjectId(id))).first();

        if (ride != null && ride.getString("userEmail").equals(user.get("email"))) {
            rides.deleteOne(new Document("_id", new ObjectId(id)));
            response.put("success", true);
        } else {
            response.put("success", false);
            response.put("message", "Cannot delete this ride");
        }

        resp.getWriter().write(gson.toJson(response));
    }
}