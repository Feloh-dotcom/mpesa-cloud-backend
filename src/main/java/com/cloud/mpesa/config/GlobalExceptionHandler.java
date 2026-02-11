package com.cloud.mpesa.config;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Global Exception Handler
 * Handles all exceptions across the application
 * Returns consistent error responses without exposing system details
 * 
 * Handles:
 * - Validation errors (400)
 * - JSON parsing errors (400)
 * - Authentication errors (401)
 * - Not found errors (404)
 * - Business logic errors (400)
 * - Generic exceptions (500)
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = Logger.getLogger(GlobalExceptionHandler.class.getName());

    // ====================================
    // JSON PARSING / DESERIALIZATION ERRORS
    // ====================================

    /**
     * Handle malformed JSON or invalid data types
     * Example: sending string where number is expected
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException ex,
            WebRequest request) {

        String message = "Malformed JSON payload";
        Map<String, String> errors = new HashMap<>();

        // Parse specific JSON errors
        if (ex.getCause() instanceof InvalidFormatException) {
            InvalidFormatException ife = (InvalidFormatException) ex.getCause();
            String fieldName = ife.getPath().isEmpty() ? "unknown" : ife.getPath().get(0).getFieldName();
            String expectedType = ife.getTargetType().getSimpleName();
            errors.put(fieldName, "Invalid format. Expected " + expectedType + ", got " + ife.getValue().getClass().getSimpleName());
            message = "Invalid data type in field: " + fieldName;
        } else if (ex.getCause() instanceof MismatchedInputException) {
            MismatchedInputException mie = (MismatchedInputException) ex.getCause();
            String fieldName = mie.getPath().isEmpty() ? "unknown" : mie.getPath().get(0).getFieldName();
            errors.put(fieldName, "Missing or invalid value");
            message = "Invalid value in field: " + fieldName;
        } else if (ex.getCause() instanceof JsonMappingException) {
            JsonMappingException jme = (JsonMappingException) ex.getCause();
            errors.put("payload", "Invalid JSON structure: " + jme.getOriginalMessage());
            message = "Invalid JSON structure";
        } else {
            errors.put("payload", "Request body is not valid JSON or is missing");
        }

        ErrorResponse errorResponse = new ErrorResponse(message, HttpStatus.BAD_REQUEST.value(), errors);
        logger.warning("JSON parsing error: " + message + " - " + errors);
        return ResponseEntity.badRequest().body(errorResponse);
    }

    // ====================================
    // Validation Exceptions
    // ====================================

    /**
     * Handle validation errors from @Valid annotation
     * Occurs when DTO field validation fails
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex,
            WebRequest request) {

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        ErrorResponse errorResponse = new ErrorResponse(
            "Validation failed",
            HttpStatus.BAD_REQUEST.value(),
            errors
        );

        logger.warning("Validation error: " + errors);
        return ResponseEntity.badRequest().body(errorResponse);
    }

    // ====================================
    // Authentication Exceptions
    // ====================================

    /**
     * Handle authentication failures
     */
    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(
            AuthenticationException ex,
            WebRequest request) {

        ErrorResponse errorResponse = new ErrorResponse(
            "Authentication failed",
            HttpStatus.UNAUTHORIZED.value(),
            null
        );

        logger.warning("Authentication error: " + ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
    }

    /**
     * Handle bad credentials
     */
    @ExceptionHandler(BadCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ResponseEntity<ErrorResponse> handleBadCredentialsException(
            BadCredentialsException ex,
            WebRequest request) {

        ErrorResponse errorResponse = new ErrorResponse(
            "Invalid credentials",
            HttpStatus.UNAUTHORIZED.value(),
            null
        );

        logger.warning("Bad credentials attempt");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
    }

    // ====================================
    // Business Logic Exceptions
    // ====================================

    /**
     * Handle runtime exceptions (business logic errors)
     */
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ErrorResponse> handleRuntimeException(
            RuntimeException ex,
            WebRequest request) {

        // Log the actual error internally
        logger.warning("Runtime exception: " + ex.getMessage());

        // For business logic errors, return the specific message so the
        // client (dashboard) can display a helpful reason instead of a
        // generic "Operation failed".
        String message = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "Operation failed";

        ErrorResponse errorResponse = new ErrorResponse(
            message,
            HttpStatus.BAD_REQUEST.value(),
            null
        );

        return ResponseEntity.badRequest().body(errorResponse);
    }

    // ====================================
    // Resource Not Found
    // ====================================

    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<ErrorResponse> handleNotFoundException(
            NoHandlerFoundException ex,
            WebRequest request) {

        ErrorResponse errorResponse = new ErrorResponse(
            "Resource not found",
            HttpStatus.NOT_FOUND.value(),
            null
        );

        logger.info("Resource not found: " + ex.getRequestURL());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    // ====================================
    // Generic Exception Handler
    // ====================================

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResponseEntity<ErrorResponse> handleGlobalException(
            Exception ex,
            WebRequest request) {

        // Log full error internally for debugging
        logger.severe("Unhandled exception: " + ex.getClass().getName() + " - " + ex.getMessage());
        ex.printStackTrace();

        // Don't expose details to client
        ErrorResponse errorResponse = new ErrorResponse(
            "Internal server error",
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            null
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }

    // ====================================
    // Error Response DTO
    // ====================================

    public static class ErrorResponse {
        private String message;
        private int status;
        private LocalDateTime timestamp;
        private Map<String, String> errors;

        public ErrorResponse(String message, int status, Map<String, String> errors) {
            this.message = message;
            this.status = status;
            this.timestamp = LocalDateTime.now();
            this.errors = errors;
        }

        // Getters
        public String getMessage() {
            return message;
        }

        public int getStatus() {
            return status;
        }

        public LocalDateTime getTimestamp() {
            return timestamp;
        }

        public Map<String, String> getErrors() {
            return errors;
        }
    }
}
