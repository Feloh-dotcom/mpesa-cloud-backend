package com.cloud.mpesa.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Validation Error Response DTO
 * 
 * JSON Structure:
 * {
 *   "status": "ERROR",
 *   "message": "Validation failed",
 *   "code": "VALIDATION_ERROR",
 *   "timestamp": "2026-01-25T14:30:00",
 *   "errors": {
 *     "saleId": "Sale ID is required",
 *     "totalAmount": "Total amount must be greater than 0"
 *   }
 * }
 */
@Data
@NoArgsConstructor
public class ValidationErrorResponse {
    private String status;
    private String message;
    private String code;
    private LocalDateTime timestamp;
    private Map<String, String> errors;

    public ValidationErrorResponse(String message, String code) {
        this.status = "ERROR";
        this.message = message;
        this.code = code;
        this.timestamp = LocalDateTime.now();
        this.errors = new HashMap<>();
    }

    public ValidationErrorResponse(String message, String code, Map<String, String> errors) {
        this.status = "ERROR";
        this.message = message;
        this.code = code;
        this.timestamp = LocalDateTime.now();
        this.errors = errors;
    }

    public void addError(String fieldName, String errorMessage) {
        if (this.errors == null) {
            this.errors = new HashMap<>();
        }
        this.errors.put(fieldName, errorMessage);
    }

    public void addErrors(Map<String, String> newErrors) {
        if (this.errors == null) {
            this.errors = new HashMap<>();
        }
        this.errors.putAll(newErrors);
    }
}
