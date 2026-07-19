package com.shanmugapriya.expensetracker.service;

import com.shanmugapriya.expensetracker.dto.CreateExpenseRequest;
import com.shanmugapriya.expensetracker.dto.ExpenseListResponse;
import com.shanmugapriya.expensetracker.model.Expense;
import com.shanmugapriya.expensetracker.repository.ExpenseRepository;
import com.shanmugapriya.expensetracker.util.ResourceNotFoundException;
import com.shanmugapriya.expensetracker.util.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * These tests never touch AWS — ExpenseRepository is fully mocked.
 * This is the point of separating business logic from the AWS SDK: the entire
 * rules layer (validation, totals, filtering) is verifiable in milliseconds,
 * with no Docker, no LocalStack, no network calls.
 */
@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository repository;

    private ExpenseService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseService(repository);
    }

    @Test
    void createExpense_savesValidExpense() {
        CreateExpenseRequest request = validRequest();
        when(repository.save(any(Expense.class))).thenAnswer(inv -> inv.getArgument(0));

        Expense result = service.createExpense(request);

        assertNotNull(result.getExpenseId());
        assertEquals("user-1", result.getUserId());
        assertEquals(new BigDecimal("250.00"), result.getAmount());
        verify(repository, times(1)).save(any(Expense.class));
    }

    @Test
    void createExpense_rejectsMissingUserId() {
        CreateExpenseRequest request = validRequest();
        request.setUserId(null);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.createExpense(request));
        assertTrue(ex.getMessage().contains("userId"));
        verify(repository, never()).save(any());
    }

    @Test
    void createExpense_rejectsZeroOrNegativeAmount() {
        CreateExpenseRequest request = validRequest();
        request.setAmount(BigDecimal.ZERO);

        assertThrows(ValidationException.class, () -> service.createExpense(request));
    }

    @Test
    void createExpense_rejectsFutureDate() {
        CreateExpenseRequest request = validRequest();
        request.setDate(LocalDate.now().plusDays(1));

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.createExpense(request));
        assertTrue(ex.getMessage().contains("future"));
    }

    @Test
    void listExpenses_computesCorrectTotal() {
        List<Expense> expenses = List.of(
                expense("50.00", LocalDate.of(2026, 7, 5)),
                expense("75.50", LocalDate.of(2026, 7, 10))
        );
        when(repository.findAllByUserId("user-1")).thenReturn(expenses);

        ExpenseListResponse result = service.listExpenses("user-1", null);

        assertEquals(2, result.getCount());
        assertEquals(new BigDecimal("125.50"), result.getTotal());
    }

    @Test
    void listExpenses_filtersToRequestedMonth() {
        List<Expense> expenses = List.of(
                expense("50.00", LocalDate.of(2026, 7, 5)),
                expense("75.50", LocalDate.of(2026, 6, 10))
        );
        when(repository.findAllByUserId("user-1")).thenReturn(expenses);

        ExpenseListResponse result = service.listExpenses("user-1", "2026-07");

        assertEquals(1, result.getCount());
        assertEquals(new BigDecimal("50.00"), result.getTotal());
    }

    @Test
    void listExpenses_rejectsMissingUserId() {
        assertThrows(ValidationException.class, () -> service.listExpenses(null, null));
    }

    @Test
    void deleteExpense_throwsWhenNotFound() {
        when(repository.findByUserIdAndExpenseId("user-1", "missing-id")).thenReturn(null);

        assertThrows(ResourceNotFoundException.class,
                () -> service.deleteExpense("user-1", "missing-id"));
        verify(repository, never()).delete(any(), any());
    }

    @Test
    void deleteExpense_deletesWhenFound() {
        Expense existing = expense("20.00", LocalDate.now());
        when(repository.findByUserIdAndExpenseId("user-1", existing.getExpenseId())).thenReturn(existing);

        service.deleteExpense("user-1", existing.getExpenseId());

        verify(repository, times(1)).delete("user-1", existing.getExpenseId());
    }

    // ---- helpers ----

    private CreateExpenseRequest validRequest() {
        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setUserId("user-1");
        request.setCategory("Food");
        request.setAmount(new BigDecimal("250.00"));
        request.setDescription("Groceries");
        request.setDate(LocalDate.now());
        return request;
    }

    private Expense expense(String amount, LocalDate date) {
        return new Expense("user-1", java.util.UUID.randomUUID().toString(), "Food",
                new BigDecimal(amount), "test", date, "2026-07-01T00:00:00Z");
    }
}
