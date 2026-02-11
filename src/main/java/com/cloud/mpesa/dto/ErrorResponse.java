package com.cloud.mpesa.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Error Response DTO
 * Standard error response for all API endpoints
 * 
 * JSON Structure:
 * {
 *   "status": "ERROR",
 *   "message": "Error message",
 *   "code": "ERROR_CODE",
 *   "timestamp": "2026-01-27T08:23:20"
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {
    private String status = "ERROR";
    private String message;
    private String code;
    private LocalDateTime timestamp = LocalDateTime.now();

    /**
     * Constructor with message only
     */
    public ErrorResponse(String message) {
        this.status = "ERROR";
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }

    /**
     * Constructor with message and code
     */
    public ErrorResponse(String message, String code) {
        this.status = "ERROR";
        this.message = message;
        this.code = code;
        this.timestamp = LocalDateTime.now();
    }
}
