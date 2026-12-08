package com.smartwaste.exception;

import jakarta.servlet.ServletException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns every exception into a short JSON message like {"error": "..."} so users never see stack traces.
 * Details are written to the server log instead.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApi(ApiException e) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", e.getMessage());
        if (e.getFieldErrors() != null && !e.getFieldErrors().isEmpty()) {
            body.put("fieldErrors", e.getFieldErrors());
        }
        return ResponseEntity.status(e.getStatus()).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError fe : e.getBindingResult().getFieldErrors()) {
            boolean required = "NotBlank".equals(fe.getCode()) || "NotNull".equals(fe.getCode());
            if (!fields.containsKey(fe.getField()) || required) {
                fields.put(fe.getField(), fe.getDefaultMessage());
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", fields.isEmpty() ? "Please check the form and try again." : fields.values().iterator().next());
        body.put("fieldErrors", fields);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleTooLarge(MaxUploadSizeExceededException e) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Map.of("error", "The image is too large. The maximum size is 5 MB."));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> handleBadInput(Exception e) {
        return ResponseEntity.badRequest().body(Map.of("error", "The request could not be understood. Please check your input."));
    }

    /** 404 (unknown URL), 405 (wrong method), 415 ... raised by Spring MVC itself. */
    @ExceptionHandler(ServletException.class)
    public ResponseEntity<Map<String, Object>> handleServlet(ServletException e) {
        int code = 400;
        if (e instanceof ErrorResponse er) {
            code = er.getStatusCode().value();
        }
        String message = switch (code) {
            case 404 -> "Not found.";
            case 405 -> "This action is not allowed here.";
            default -> "Bad request.";
        };
        return ResponseEntity.status(code).body(Map.of("error", message));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, Object>> handleDatabase(DataAccessException e) {
        log.error("Database error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Unable to reach the database right now. Please try again shortly."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOther(Exception e) {
        log.error("Unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Something went wrong on our side. Please try again."));
    }
}
