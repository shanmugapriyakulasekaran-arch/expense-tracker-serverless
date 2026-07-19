package com.shanmugapriya.expensetracker.handler;

import java.util.Map;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.shanmugapriya.expensetracker.dto.ApiError;
import com.shanmugapriya.expensetracker.dto.CreateExpenseRequest;
import com.shanmugapriya.expensetracker.dto.ExpenseListResponse;
import com.shanmugapriya.expensetracker.model.Expense;
import com.shanmugapriya.expensetracker.repository.ExpenseRepository;
import com.shanmugapriya.expensetracker.service.ExpenseService;
import com.shanmugapriya.expensetracker.util.JsonUtil;
import com.shanmugapriya.expensetracker.util.ResourceNotFoundException;
import com.shanmugapriya.expensetracker.util.ValidationException;

import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

/**
 * Entry point AWS Lambda invokes for every API Gateway request.
 *
 * Design note: the DynamoDbClient / ExpenseService are built ONCE as instance fields,
 * not inside handleRequest(). Lambda reuses the same execution environment across
 * "warm" invocations, so anything expensive to construct (SDK clients, service objects)
 * should be built outside the handler method — this is a standard Lambda cold-start
 * optimization.
 */
public class ExpenseApiHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final ExpenseService expenseService;

    public ExpenseApiHandler() {
        var clientBuilder = DynamoDbClient.builder();

        String endpointOverride = System.getenv("DYNAMODB_ENDPOINT_OVERRIDE");
        if (endpointOverride != null && !endpointOverride.isBlank()) {
            clientBuilder = clientBuilder.endpointOverride(java.net.URI.create(endpointOverride));
        }

        DynamoDbClient dynamoDbClient = clientBuilder.build();
        DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder()
            .dynamoDbClient(dynamoDbClient)
            .build();
        this.expenseService = new ExpenseService(new ExpenseRepository(enhancedClient));
    }

    // Constructor used by tests to inject a mocked/fake service without touching AWS.
    public ExpenseApiHandler(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent request, Context context) {
        String method = request.getHttpMethod();
        String path = request.getPath();

        try {
            if ("POST".equalsIgnoreCase(method) && path.endsWith("/expenses")) {
                return handleCreate(request);
            }
            if ("GET".equalsIgnoreCase(method) && path.endsWith("/expenses")) {
                return handleList(request);
            }
            if ("DELETE".equalsIgnoreCase(method) && path.contains("/expenses/")) {
                return handleDelete(request);
            }

            return errorResponse(404, "NOT_FOUND", "No route for " + method + " " + path);

        } catch (ValidationException ve) {
            return errorResponse(400, "VALIDATION_ERROR", ve.getMessage());
        } catch (ResourceNotFoundException nfe) {
            return errorResponse(404, "NOT_FOUND", nfe.getMessage());
        } catch (Exception e) {
            context.getLogger().log("Unhandled error: " + e);
            return errorResponse(500, "INTERNAL_ERROR", "Something went wrong. Please try again.");
        }
    }

    private APIGatewayProxyResponseEvent handleCreate(APIGatewayProxyRequestEvent request) throws Exception {
        CreateExpenseRequest body = JsonUtil.MAPPER.readValue(request.getBody(), CreateExpenseRequest.class);
        Expense created = expenseService.createExpense(body);
        return successResponse(201, created);
    }

    private APIGatewayProxyResponseEvent handleList(APIGatewayProxyRequestEvent request) {
        Map<String, String> params = request.getQueryStringParameters();
        String userId = params != null ? params.get("userId") : null;
        String month = params != null ? params.get("month") : null;

        ExpenseListResponse result = expenseService.listExpenses(userId, month);
        return successResponse(200, result);
    }

    private APIGatewayProxyResponseEvent handleDelete(APIGatewayProxyRequestEvent request) {
        String path = request.getPath();
        String expenseId = path.substring(path.lastIndexOf('/') + 1);

        Map<String, String> params = request.getQueryStringParameters();
        String userId = params != null ? params.get("userId") : null;

        expenseService.deleteExpense(userId, expenseId);
        return successResponse(204, null);
    }

    // ---- response helpers ----

    private APIGatewayProxyResponseEvent successResponse(int statusCode, Object body) {
        try {
            String json = body == null ? "" : JsonUtil.MAPPER.writeValueAsString(body);
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(statusCode)
                    .withHeaders(Map.of("Content-Type", "application/json"))
                    .withBody(json);
        } catch (Exception e) {
            return errorResponse(500, "SERIALIZATION_ERROR", "Failed to serialize response");
        }
    }

    private APIGatewayProxyResponseEvent errorResponse(int statusCode, String code, String message) {
        try {
            String json = JsonUtil.MAPPER.writeValueAsString(new ApiError(message, code));
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(statusCode)
                    .withHeaders(Map.of("Content-Type", "application/json"))
                    .withBody(json);
        } catch (Exception e) {
            return new APIGatewayProxyResponseEvent().withStatusCode(500).withBody("{\"message\":\"fatal error\"}");
        }
    }
}
