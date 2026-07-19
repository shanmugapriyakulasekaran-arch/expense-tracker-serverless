package com.shanmugapriya.expensetracker.service;

import com.shanmugapriya.expensetracker.dto.CreateExpenseRequest;
import com.shanmugapriya.expensetracker.dto.ExpenseListResponse;
import com.shanmugapriya.expensetracker.model.Expense;
import com.shanmugapriya.expensetracker.repository.ExpenseRepository;
import com.shanmugapriya.expensetracker.util.ResourceNotFoundException;
import com.shanmugapriya.expensetracker.util.ValidationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * All business rules live here. Deliberately contains NO AWS SDK imports —
 * it only knows about ExpenseRepository as an interface-shaped dependency,
 * which means this entire class can be unit tested with a mocked repository
 * and zero AWS credentials, containers, or network calls. See ExpenseServiceTest.
 */
public class ExpenseService {

    private final ExpenseRepository repository;

    public ExpenseService(ExpenseRepository repository) {
        this.repository = repository;
    }

    public Expense createExpense(CreateExpenseRequest request) {
        validate(request);

        Expense expense = new Expense(
                request.getUserId(),
                UUID.randomUUID().toString(),
                request.getCategory(),
                request.getAmount(),
                request.getDescription(),
                request.getDate(),
                Instant.now().toString()
        );

        return repository.save(expense);
    }

    public ExpenseListResponse listExpenses(String userId, String monthFilter) {
        if (userId == null || userId.isBlank()) {
            throw new ValidationException("userId is required");
        }

        List<Expense> expenses = repository.findAllByUserId(userId);

        if (monthFilter != null && !monthFilter.isBlank()) {
            YearMonth targetMonth = parseMonthFilter(monthFilter);
            expenses = expenses.stream()
                    .filter(e -> YearMonth.from(e.getDate()).equals(targetMonth))
                    .collect(Collectors.toList());
        }

        BigDecimal total = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ExpenseListResponse(expenses, total);
    }

    public void deleteExpense(String userId, String expenseId) {
        if (userId == null || userId.isBlank() || expenseId == null || expenseId.isBlank()) {
            throw new ValidationException("userId and expenseId are required");
        }

        Expense existing = repository.findByUserIdAndExpenseId(userId, expenseId);
        if (existing == null) {
            throw new ResourceNotFoundException(
                    "Expense not found: " + expenseId + " for user " + userId);
        }

        repository.delete(userId, expenseId);
    }

    // ---- helpers ----

    private void validate(CreateExpenseRequest request) {
        if (request.getUserId() == null || request.getUserId().isBlank()) {
            throw new ValidationException("userId is required");
        }
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("amount must be greater than zero");
        }
        if (request.getCategory() == null || request.getCategory().isBlank()) {
            throw new ValidationException("category is required");
        }
        if (request.getDate() == null) {
            throw new ValidationException("date is required");
        }
        if (request.getDate().isAfter(LocalDate.now())) {
            throw new ValidationException("date cannot be in the future");
        }
    }

    private YearMonth parseMonthFilter(String monthFilter) {
        try {
            // Accept either "2026-07" or "07" (assumes current year) for convenience
            if (monthFilter.contains("-")) {
                return YearMonth.parse(monthFilter);
            }
            int month = Integer.parseInt(monthFilter);
            return YearMonth.of(LocalDate.now().getYear(), month);
        } catch (Exception e) {
            throw new ValidationException("Invalid month filter: " + monthFilter);
        }
    }
}
