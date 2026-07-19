package com.shanmugapriya.expensetracker.repository;

import com.shanmugapriya.expensetracker.model.Expense;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * All AWS-specific DynamoDB code lives here, and ONLY here.
 * The service layer never imports the AWS SDK directly — this is what makes
 * ExpenseService unit-testable without touching AWS at all (see ExpenseServiceTest).
 */
public class ExpenseRepository {

    private static final String TABLE_NAME = System.getenv().getOrDefault("EXPENSES_TABLE", "Expenses");

    private final DynamoDbTable<Expense> table;

    public ExpenseRepository(DynamoDbEnhancedClient enhancedClient) {
        this.table = enhancedClient.table(TABLE_NAME, TableSchema.fromBean(Expense.class));
    }

    public Expense save(Expense expense) {
        table.putItem(expense);
        return expense;
    }

    public List<Expense> findAllByUserId(String userId) {
        QueryConditional queryConditional = QueryConditional
                .keyEqualTo(Key.builder().partitionValue(userId).build());

        return table.query(queryConditional)
                .items()
                .stream()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public Expense findByUserIdAndExpenseId(String userId, String expenseId) {
        Key key = Key.builder().partitionValue(userId).sortValue(expenseId).build();
        return table.getItem(key);
    }

    public void delete(String userId, String expenseId) {
        Key key = Key.builder().partitionValue(userId).sortValue(expenseId).build();
        table.deleteItem(key);
    }

    public void saveAll(List<Expense> expenses) {
        // Simple batch loop for clarity. For very large CSV imports, this could be
        // upgraded to DynamoDB's batchWriteItem (25 items per call) for efficiency.
        expenses.forEach(table::putItem);
    }
}
