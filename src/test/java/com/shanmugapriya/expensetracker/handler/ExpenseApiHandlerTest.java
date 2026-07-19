package com.shanmugapriya.expensetracker.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.shanmugapriya.expensetracker.dto.ExpenseListResponse;
import com.shanmugapriya.expensetracker.model.Expense;
import com.shanmugapriya.expensetracker.service.ExpenseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Tests the handler's routing and HTTP translation logic with a mocked ExpenseService.
 * This verifies the Lambda entry point behaves correctly without needing a real
 * API Gateway or DynamoDB — critical since this class can't run outside AWS otherwise.
 */
@ExtendWith(MockitoExtension.class)
class ExpenseApiHandlerTest {

    @Mock
    private ExpenseService expenseService;

    @Mock
    private Context context;

    private ExpenseApiHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ExpenseApiHandler(expenseService);
        // Lenient: not every test path logs, so avoid unnecessary stubbing failures
        org.mockito.Mockito.lenient().when(context.getLogger()).thenReturn(new NoOpLogger());
    }

    @Test
    void handleRequest_createExpense_returns201() throws Exception {
        Expense created = new Expense("user-1", "exp-1", "Food",
                new BigDecimal("100.00"), "lunch", LocalDate.now(), "2026-07-01T00:00:00Z");
        when(expenseService.createExpense(any())).thenReturn(created);

        APIGatewayProxyRequestEvent request = new APIGatewayProxyRequestEvent()
                .withHttpMethod("POST")
                .withPath("/expenses")
                .withBody("{\"userId\":\"user-1\",\"category\":\"Food\",\"amount\":100.00,"
                        + "\"description\":\"lunch\",\"date\":\"" + LocalDate.now() + "\"}");

        APIGatewayProxyResponseEvent response = handler.handleRequest(request, context);

        assertEquals(201, response.getStatusCode());
        assertTrue(response.getBody().contains("exp-1"));
    }

    @Test
    void handleRequest_listExpenses_returns200WithTotal() {
        List<Expense> expenses = List.of(
                new Expense("user-1", "e1", "Food", new BigDecimal("50.00"), "d", LocalDate.now(), "now")
        );
        when(expenseService.listExpenses("user-1", null))
                .thenReturn(new ExpenseListResponse(expenses, new BigDecimal("50.00")));

        APIGatewayProxyRequestEvent request = new APIGatewayProxyRequestEvent()
                .withHttpMethod("GET")
                .withPath("/expenses")
                .withQueryStringParameters(Map.of("userId", "user-1"));

        APIGatewayProxyResponseEvent response = handler.handleRequest(request, context);

        assertEquals(200, response.getStatusCode());
        assertTrue(response.getBody().contains("\"total\":50.00") || response.getBody().contains("\"total\":50.0"));
    }

    @Test
    void handleRequest_deleteExpense_returns204() {
        APIGatewayProxyRequestEvent request = new APIGatewayProxyRequestEvent()
                .withHttpMethod("DELETE")
                .withPath("/expenses/exp-1")
                .withQueryStringParameters(Map.of("userId", "user-1"));

        APIGatewayProxyResponseEvent response = handler.handleRequest(request, context);

        assertEquals(204, response.getStatusCode());
    }

    @Test
    void handleRequest_unknownRoute_returns404() {
        APIGatewayProxyRequestEvent request = new APIGatewayProxyRequestEvent()
                .withHttpMethod("PUT")
                .withPath("/expenses");

        APIGatewayProxyResponseEvent response = handler.handleRequest(request, context);

        assertEquals(404, response.getStatusCode());
    }

    /** Minimal no-op logger so tests don't need a real Lambda context. */
    private static class NoOpLogger implements LambdaLogger {
        @Override
        public void log(String message) { /* no-op */ }
        @Override
        public void log(byte[] message) { /* no-op */ }
    }
}
