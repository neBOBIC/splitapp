package com.splitapp.model;

import java.math.BigDecimal;

/** Represents a simplified debt: fromUser owes toUser the given amount. */
public class DebtEntry {
    private int fromUserId;
    private String fromName;
    private int toUserId;
    private String toName;
    private BigDecimal amount;

    public DebtEntry(int fromUserId, String fromName, int toUserId, String toName, BigDecimal amount) {
        this.fromUserId = fromUserId;
        this.fromName   = fromName;
        this.toUserId   = toUserId;
        this.toName     = toName;
        this.amount     = amount;
    }

    public int getFromUserId()      { return fromUserId; }
    public String getFromName()     { return fromName; }
    public int getToUserId()        { return toUserId; }
    public String getToName()       { return toName; }
    public BigDecimal getAmount()   { return amount; }

    @Override
    public String toString() {
        return fromName + " → " + toName + ": " + String.format("%.2f", amount) + " MDL";
    }
}
