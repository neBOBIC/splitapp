package com.splitapp.model;

import java.time.LocalDateTime;

public class User {
    private int id;
    private String email;
    private String passwordHash;
    private String displayName;
    private LocalDateTime createdAt;

    public User() {}
    public User(int id, String email, String displayName) {
        this.id = id; this.email = email; this.displayName = displayName;
    }

    public int getId()                         { return id; }
    public void setId(int id)                  { this.id = id; }
    public String getEmail()                   { return email; }
    public void setEmail(String e)             { this.email = e; }
    public String getPasswordHash()            { return passwordHash; }
    public void setPasswordHash(String h)      { this.passwordHash = h; }
    public String getDisplayName()             { return displayName; }
    public void setDisplayName(String n)       { this.displayName = n; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime dt) { this.createdAt = dt; }

    @Override public String toString() { return displayName != null ? displayName : email; }
}
