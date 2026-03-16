package com.splitapp.model;

import java.time.LocalDateTime;

public class Group {
    private int id;
    private String name;
    private String description;
    private int creatorId;
    private String inviteCode;
    private LocalDateTime createdAt;

    public Group() {}

    public int getId()                          { return id; }
    public void setId(int id)                   { this.id = id; }
    public String getName()                     { return name; }
    public void setName(String name)            { this.name = name; }
    public String getDescription()              { return description; }
    public void setDescription(String d)        { this.description = d; }
    public int getCreatorId()                   { return creatorId; }
    public void setCreatorId(int c)             { this.creatorId = c; }
    public String getInviteCode()               { return inviteCode; }
    public void setInviteCode(String code)      { this.inviteCode = code; }
    public LocalDateTime getCreatedAt()         { return createdAt; }
    public void setCreatedAt(LocalDateTime dt)  { this.createdAt = dt; }

    @Override public String toString() { return name; }
}
