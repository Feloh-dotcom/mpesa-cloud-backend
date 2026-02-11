package com.cloud.mpesa.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Success Response DTO
 * Standard success response for all API endpoints
 * 
 * JSON Structure:
 * {
 *   "status": "SUCCESS",
 *   "message": "Success message",
 *   "data": { ... },
 *   "timestamp": "2026-01-27T08:23:20"
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SuccessResponse {
    private String status = "SUCCESS";
    private String message;
    private Object data;
    private Long timestamp;

    /**
     * Constructor with message and data
     */
    public SuccessResponse(String message, Object data) {
        this.status = "SUCCESS";
        this.message = message;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * Constructor with message only
     */
    public SuccessResponse(String message) {
        this.status = "SUCCESS";
        this.message = message;
        this.timestamp = System.currentTimeMillis();
    }
}
