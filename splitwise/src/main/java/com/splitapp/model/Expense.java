package com.splitapp.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Expense {

    public enum Category { Food, Transport, Accommodation, Entertainment, Utilities, Shopping, Other }
    public enum SplitType { equal, percentage }

    private int id;
    private int groupId;
    private int paidByUserId;
    private String paidByName;      // denormalized for display
    private BigDecimal amount;
    private String description;
    private Category category;
    private LocalDate expenseDate;
    private SplitType splitType;
    private int createdBy;
    private LocalDateTime createdAt;

    // Loaded separately
    private List<ExpenseParticipant> participants = new ArrayList<>();

    public Expense() {
        this.category  = Category.Other;
        this.splitType = SplitType.equal;
        this.expenseDate = LocalDate.now();
    }

    public int getId()                                  { return id; }
    public void setId(int id)                           { this.id = id; }
    public int getGroupId()                             { return groupId; }
    public void setGroupId(int g)                       { this.groupId = g; }
    public int getPaidByUserId()                        { return paidByUserId; }
    public void setPaidByUserId(int p)                  { this.paidByUserId = p; }
    public String getPaidByName()                       { return paidByName; }
    public void setPaidByName(String n)                 { this.paidByName = n; }
    public BigDecimal getAmount()                       { return amount; }
    public void setAmount(BigDecimal a)                 { this.amount = a; }
    public String getDescription()                      { return description; }
    public void setDescription(String d)                { this.description = d; }
    public Category getCategory()                       { return category; }
    public void setCategory(Category c)                 { this.category = c; }
    public LocalDate getExpenseDate()                   { return expenseDate; }
    public void setExpenseDate(LocalDate d)             { this.expenseDate = d; }
    public SplitType getSplitType()                     { return splitType; }
    public void setSplitType(SplitType t)               { this.splitType = t; }
    public int getCreatedBy()                           { return createdBy; }
    public void setCreatedBy(int c)                     { this.createdBy = c; }
    public LocalDateTime getCreatedAt()                 { return createdAt; }
    public void setCreatedAt(LocalDateTime dt)          { this.createdAt = dt; }
    public List<ExpenseParticipant> getParticipants()   { return participants; }
    public void setParticipants(List<ExpenseParticipant> p) { this.participants = p; }
}
