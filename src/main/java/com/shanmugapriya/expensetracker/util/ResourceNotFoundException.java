package com.shanmugapriya.expensetracker.util;

/**
 * Thrown when a requested expense doesn't exist (or doesn't belong to the given user).
 * Mapped to HTTP 404 by the Lambda handler.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
