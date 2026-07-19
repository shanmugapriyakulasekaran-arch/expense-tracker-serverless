package com.shanmugapriya.expensetracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Incoming request body for POST /expenses.
 * Kept separate from the Expense model so the API contract can evolve
 * independently of the DynamoDB schema.
 */
public class CreateExpenseRequest {

    private String userId;
    private String category;
    private BigDecimal amount;
    private String description;
    private LocalDate date;

    public CreateExpenseRequest() {
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }
}
