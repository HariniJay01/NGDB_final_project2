package com.nit.campus.models;

public class Message {
    private String id;
    private String fromEmail;
    private String fromName;
    private String toEmail;
    private String toName;
    private String message;
    private long timestamp;
    private boolean read;

    public Message() {}

    public Message(String fromEmail, String fromName, String toEmail, String toName, String message) {
        this.fromEmail = fromEmail;
        this.fromName = fromName;
        this.toEmail = toEmail;
        this.toName = toName;
        this.message = message;
        this.timestamp = System.currentTimeMillis();
        this.read = false;
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getFromEmail() { return fromEmail; }
    public void setFromEmail(String fromEmail) { this.fromEmail = fromEmail; }
    
    public String getFromName() { return fromName; }
    public void setFromName(String fromName) { this.fromName = fromName; }
    
    public String getToEmail() { return toEmail; }
    public void setToEmail(String toEmail) { this.toEmail = toEmail; }
    
    public String getToName() { return toName; }
    public void setToName(String toName) { this.toName = toName; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}