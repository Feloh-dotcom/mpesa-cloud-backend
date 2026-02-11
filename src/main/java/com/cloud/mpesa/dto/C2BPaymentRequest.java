package com.cloud.mpesa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * C2B Payment Request DTO - For M-Pesa payment initiation
 * 
 * JSON Structure Expected:
 * {
 *   "phoneNumber": "254712345678",
 *   "amount": 1000.00,
 *   "tillNumber": "123456",
 *   "shortCode": "174379",
 *   "accountReference": "ORDER-123",
 *   "description": "Payment for order"
 * }
 * 
 * Validation Rules:
 * - phoneNumber: Required, Kenyan format (254..., 07..., +254...)
 * - amount: Required, > 0, <= 999999.99
 * - tillNumber: Required, 5-20 chars, numeric
 * - shortCode: Required, 5-15 chars, numeric
 * - accountReference: Optional, max 100 chars, alphanumeric
 * - description: Optional, max 500 chars
 */
public class C2BPaymentRequest {

    @NotBlank(message = "Phone number is required")
    @Size(min = 10, max = 20, message = "Phone number must be between 10 and 20 characters")
    @Pattern(regexp = "^(\\+?254|0)[0-9]{9}$", message = "Phone number must be valid Kenyan format (254712345678, 0712345678, or +254712345678)")
    @JsonProperty("phoneNumber")
    private String phoneNumber;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.00", message = "Amount must be at least 1.00")
    @DecimalMax(value = "999999.99", message = "Amount must not exceed 999999.99")
    @JsonProperty("amount")
    private BigDecimal amount;

    @NotBlank(message = "Till number is required")
    @Size(min = 5, max = 20, message = "Till number must be between 5 and 20 characters")
    @Pattern(regexp = "^[0-9]+$", message = "Till number must contain only digits")
    @JsonProperty("tillNumber")
    private String tillNumber;

    @NotBlank(message = "Short code is required")
    @Size(min = 5, max = 15, message = "Short code must be between 5 and 15 characters")
    @Pattern(regexp = "^[0-9]+$", message = "Short code must contain only digits")
    @JsonProperty("shortCode")
    private String shortCode;

    @Size(max = 100, message = "Account reference must not exceed 100 characters")
    @Pattern(regexp = "^[A-Za-z0-9\\-_.]*$", message = "Account reference must contain only alphanumeric characters, hyphens, underscores, and dots")
    @JsonProperty("accountReference")
    private String accountReference;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @JsonProperty("description")
    private String description;

    public C2BPaymentRequest() {}

    public C2BPaymentRequest(String phoneNumber, BigDecimal amount, String tillNumber, String shortCode) {
        this.phoneNumber = phoneNumber;
        this.amount = amount;
        this.tillNumber = tillNumber;
        this.shortCode = shortCode;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getTillNumber() {
        return tillNumber;
    }

    public void setTillNumber(String tillNumber) {
        this.tillNumber = tillNumber;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public String getAccountReference() {
        return accountReference;
    }

    public void setAccountReference(String accountReference) {
        this.accountReference = accountReference;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
