package com.smartwaste.exception;

import java.util.Map;

/** Thrown by services/controllers to send a friendly error message and HTTP status to the browser. */
public class ApiException extends RuntimeException {
    private final int status;
    private final Map<String, String> fieldErrors;

    public ApiException(int status, String message) {
        this(status, message, null);
    }

    public ApiException(int status, String message, Map<String, String> fieldErrors) {
        super(message);
        this.status = status;
        this.fieldErrors = fieldErrors;
    }

    public int getStatus() { return status; }

    public Map<String, String> getFieldErrors() { return fieldErrors; }

    public static ApiException badRequest(String message) { return new ApiException(400, message); }

    public static ApiException unauthorized(String message) { return new ApiException(401, message); }

    public static ApiException forbidden(String message) { return new ApiException(403, message); }

    public static ApiException notFound(String message) { return new ApiException(404, message); }

    public static ApiException conflict(String message) { return new ApiException(409, message); }
}
