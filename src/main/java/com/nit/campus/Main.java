package com.nit.campus;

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
        SQLiteConnection.initDatabase();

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
        context.addServlet(new ServletHolder(new ChatServlet()), "/api/chat/*");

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