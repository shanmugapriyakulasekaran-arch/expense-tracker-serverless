package com.shanmugapriya.expensetracker.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Response shape for a filtered/listed set of expenses, including a computed total.
 * Computing the total here (service layer) rather than making the client sum it up
 * keeps business logic out of the frontend/consumer.
 */
public class ExpenseListResponse {

    private List<?> expenses;
    private BigDecimal total;
    private int count;

    public ExpenseListResponse() {
    }

    public ExpenseListResponse(List<?> expenses, BigDecimal total) {
        this.expenses = expenses;
        this.total = total;
        this.count = expenses == null ? 0 : expenses.size();
    }

    public List<?> getExpenses() {
        return expenses;
    }

    public void setExpenses(List<?> expenses) {
        this.expenses = expenses;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }
}
