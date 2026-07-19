package com.shanmugapriya.expensetracker.dto;

/**
 * Simple standard error payload returned to API Gateway on failures,
 * so clients always get a consistent JSON error shape.
 */
public class ApiError {

    private String message;
    private String errorCode;

    public ApiError() {
    }

    public ApiError(String message, String errorCode) {
        this.message = message;
        this.errorCode = errorCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }
}
