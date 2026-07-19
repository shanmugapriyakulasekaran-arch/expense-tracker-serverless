package com.shanmugapriya.expensetracker.model;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Represents a single expense record.
 *
 * DynamoDB key design:
 *  - Partition key: userId   -> all of one user's expenses live on the same partition,
 *                               making "list my expenses" a single, efficient Query (not a Scan).
 *  - Sort key:      expenseId -> unique per expense, allows range queries if needed later
 *                                (e.g. by date-prefixed sort key).
 */
@DynamoDbBean
public class Expense {

    private String userId;
    private String expenseId;
    private String category;
    private BigDecimal amount;
    private String description;
    private LocalDate date;
    private String createdAt;

    public Expense() {
        // required no-arg constructor for the DynamoDB Enhanced Client
    }

    public Expense(String userId, String expenseId, String category, BigDecimal amount,
                    String description, LocalDate date, String createdAt) {
        this.userId = userId;
        this.expenseId = expenseId;
        this.category = category;
        this.amount = amount;
        this.description = description;
        this.date = date;
        this.createdAt = createdAt;
    }

    @DynamoDbPartitionKey
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    @DynamoDbSortKey
    public String getExpenseId() {
        return expenseId;
    }

    public void setExpenseId(String expenseId) {
        this.expenseId = expenseId;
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

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Expense)) return false;
        Expense expense = (Expense) o;
        return Objects.equals(userId, expense.userId) && Objects.equals(expenseId, expense.expenseId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, expenseId);
    }

    @Override
    public String toString() {
        return "Expense{" +
                "userId='" + userId + '\'' +
                ", expenseId='" + expenseId + '\'' +
                ", category='" + category + '\'' +
                ", amount=" + amount +
                ", description='" + description + '\'' +
                ", date=" + date +
                '}';
    }
}
