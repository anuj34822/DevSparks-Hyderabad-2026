package com.bank.dao;

import java.sql.Timestamp;

/**
 * Model for AUDIT_LOG table (Issue #6).
 */
public class AuditLog {
    private int id;
    private String eventType;
    private Integer userId;
    private String description;
    private String ipAddress;
    private Timestamp timestamp;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
}
