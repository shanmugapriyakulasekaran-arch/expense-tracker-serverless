package com.shanmugapriya.expensetracker.util;

/**
 * Thrown when a request fails validation before it ever reaches DynamoDB.
 * Mapped to HTTP 400 by the Lambda handler.
 */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
