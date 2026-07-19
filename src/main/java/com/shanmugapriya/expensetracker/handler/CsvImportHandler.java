package com.shanmugapriya.expensetracker.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.S3Event;
import com.shanmugapriya.expensetracker.model.Expense;
import com.shanmugapriya.expensetracker.repository.ExpenseRepository;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Triggered automatically whenever a CSV file is uploaded to the import S3 bucket.
 * Expected CSV format (no header row):
 *   userId,category,amount,description,date(yyyy-MM-dd)
 *
 * This demonstrates the *other* major Lambda trigger pattern (event-driven, not
 * request/response via API Gateway) — deliberately kept in a separate handler class
 * from ExpenseApiHandler since they have different triggers and different concerns.
 */
public class CsvImportHandler implements RequestHandler<S3Event, String> {

    private final S3Client s3Client;
    private final ExpenseRepository repository;

    public CsvImportHandler() {
        this.s3Client = S3Client.builder().build();
        DynamoDbClient dynamoDbClient = DynamoDbClient.builder().build();
        DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder()
                .dynamoDbClient(dynamoDbClient)
                .build();
        this.repository = new ExpenseRepository(enhancedClient);
    }

    // Test constructor — inject fakes, skip real AWS clients entirely
    public CsvImportHandler(S3Client s3Client, ExpenseRepository repository) {
        this.s3Client = s3Client;
        this.repository = repository;
    }

    @Override
    public String handleRequest(S3Event event, Context context) {
        int totalImported = 0;

        for (S3Event.S3EventNotificationRecord record : event.getRecords()) {
            String bucket = record.getS3().getBucket().getName();
            String key = record.getS3().getObject().getUrlDecodedKey();

            context.getLogger().log("Processing CSV import: s3://" + bucket + "/" + key);

            List<Expense> parsed = downloadAndParse(bucket, key);
            repository.saveAll(parsed);
            totalImported += parsed.size();
        }

        String summary = "Imported " + totalImported + " expenses.";
        context.getLogger().log(summary);
        return summary;
    }

    private List<Expense> downloadAndParse(String bucket, String key) {
        List<Expense> expenses = new ArrayList<>();

        GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        try (ResponseInputStream<GetObjectResponse> s3Object = s3Client.getObject(getRequest);
             BufferedReader reader = new BufferedReader(new InputStreamReader(s3Object, StandardCharsets.UTF_8))) {

            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) continue;

                try {
                    expenses.add(parseLine(line));
                } catch (Exception e) {
                    // Skip malformed rows rather than failing the whole import —
                    // in production this would also write to a "dead letter" log/table.
                    System.err.println("Skipping malformed CSV line " + lineNumber + ": " + line);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read CSV from S3: " + key, e);
        }

        return expenses;
    }

    private Expense parseLine(String line) {
        String[] fields = line.split(",", -1);
        if (fields.length < 5) {
            throw new IllegalArgumentException("Expected 5 fields, got " + fields.length);
        }

        String userId = fields[0].trim();
        String category = fields[1].trim();
        BigDecimal amount = new BigDecimal(fields[2].trim());
        String description = fields[3].trim();
        LocalDate date = LocalDate.parse(fields[4].trim());

        return new Expense(userId, UUID.randomUUID().toString(), category, amount,
                description, date, Instant.now().toString());
    }
}
