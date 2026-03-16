package com.splitapp.model;

import java.math.BigDecimal;

public class ExpenseParticipant {
    private int id;
    private int expenseId;
    private int userId;
    private String displayName;
    private BigDecimal shareAmount;

    public ExpenseParticipant() {}
    public ExpenseParticipant(int userId, String displayName, BigDecimal shareAmount) {
        this.userId = userId;
        this.displayName = displayName;
        this.shareAmount = shareAmount;
    }

    public int getId()                          { return id; }
    public void setId(int id)                   { this.id = id; }
    public int getExpenseId()                   { return expenseId; }
    public void setExpenseId(int e)             { this.expenseId = e; }
    public int getUserId()                      { return userId; }
    public void setUserId(int u)                { this.userId = u; }
    public String getDisplayName()              { return displayName; }
    public void setDisplayName(String n)        { this.displayName = n; }
    public BigDecimal getShareAmount()          { return shareAmount; }
    public void setShareAmount(BigDecimal s)    { this.shareAmount = s; }
}
