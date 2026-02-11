package com.cloud.mpesa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * Sales Request DTO - For POS to submit completed sales
 * 
 * JSON Structure Expected:
 * {
 *   "saleId": "SALE-001-20240101-120000",
 *   "totalAmount": 5000.00,
 *   "itemsCount": 3,
 *   "paymentMethod": "CASH",
 *   "customerName": "John Doe",
 *   "phoneNumber": "254712345678",
 *   "tillId": "TILL-001",
 *   "terminalId": "TERM-001",
 *   "operatorId": "OP-001",
 *   "itemsJson": "[{\"name\":\"Item1\",\"qty\":1,\"price\":2000}]",
 *   "notes": "Optional notes"
 * }
 * 
 * Validation Rules:
 * - saleId: Required, 5-100 chars, unique
 * - totalAmount: Required, > 0, max 999999.99
 * - itemsCount: Required, >= 1
 * - paymentMethod: Required, valid enum (CASH, M_PESA, CARD, CHEQUE)
 * - tillId: Required, 5-50 chars
 * - All other fields: Optional
 */
public class SalesRequest {
    
    @NotBlank(message = "Sale ID is required")
    @Size(min = 5, max = 100, message = "Sale ID must be between 5 and 100 characters")
    @Pattern(regexp = "^[A-Z0-9\\-_]+$", message = "Sale ID must contain only uppercase letters, numbers, hyphens, and underscores")
    @JsonProperty("saleId")
    private String saleId;
    
    @NotNull(message = "Total amount is required")
    @DecimalMin(value = "0.01", message = "Total amount must be greater than 0")
    @DecimalMax(value = "999999.99", message = "Total amount must not exceed 999999.99")
    @JsonProperty("totalAmount")
    private BigDecimal totalAmount;
    
    @NotNull(message = "Items count is required")
    @Min(value = 1, message = "Items count must be at least 1")
    @Max(value = 10000, message = "Items count must not exceed 10000")
    @JsonProperty("itemsCount")
    private Integer itemsCount;
    
    @NotBlank(message = "Payment method is required")
    @Size(min = 3, max = 50, message = "Payment method must be between 3 and 50 characters")
    @Pattern(regexp = "^[A-Z_]+$", message = "Payment method must be uppercase with underscores only")
    @JsonProperty("paymentMethod")
    private String paymentMethod; // CASH, M_PESA, CARD, CHEQUE, etc.
    
    @Size(max = 255, message = "Customer name must not exceed 255 characters")
    @JsonProperty("customerName")
    private String customerName;
    
    @Size(max = 20, message = "Phone number must not exceed 20 characters")
    @Pattern(regexp = "^[0-9+\\-\\s]*$", message = "Phone number must contain only digits, +, -, and spaces")
    @JsonProperty("phoneNumber")
    private String phoneNumber;
    
    @NotBlank(message = "Till ID is required")
    @Size(min = 5, max = 50, message = "Till ID must be between 5 and 50 characters")
    @Pattern(regexp = "^[A-Z0-9\\-]+$", message = "Till ID must contain only uppercase letters, numbers, and hyphens")
    @JsonProperty("tillId")
    private String tillId;
    
    @Size(max = 50, message = "Terminal ID must not exceed 50 characters")
    @Pattern(regexp = "^[A-Z0-9\\-]*$", message = "Terminal ID must contain only uppercase letters, numbers, and hyphens")
    @JsonProperty("terminalId")
    private String terminalId;
    
    @Size(max = 50, message = "Operator ID must not exceed 50 characters")
    @JsonProperty("operatorId")
    private String operatorId;
    
    @Size(max = 2000, message = "Notes must not exceed 2000 characters")
    @JsonProperty("notes")
    private String notes;
    
    @Size(max = 10000, message = "Items JSON must not exceed 10000 characters")
    @JsonProperty("itemsJson")
    private String itemsJson; // Store line items as JSON

    public SalesRequest() {}

    public String getSaleId() {
        return saleId;
    }

    public void setSaleId(String saleId) {
        this.saleId = saleId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public Integer getItemsCount() {
        return itemsCount;
    }

    public void setItemsCount(Integer itemsCount) {
        this.itemsCount = itemsCount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getTillId() {
        return tillId;
    }

    public void setTillId(String tillId) {
        this.tillId = tillId;
    }

    public String getTerminalId() {
        return terminalId;
    }

    public void setTerminalId(String terminalId) {
        this.terminalId = terminalId;
    }

    public String getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(String operatorId) {
        this.operatorId = operatorId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getItemsJson() {
        return itemsJson;
    }

    public void setItemsJson(String itemsJson) {
        this.itemsJson = itemsJson;
    }

    @Override
    public String toString() {
        return "SalesRequest{" +
                "saleId='" + saleId + '\'' +
                ", totalAmount=" + totalAmount +
                ", itemsCount=" + itemsCount +
                ", paymentMethod='" + paymentMethod + '\'' +
                ", tillId='" + tillId + '\'' +
                '}';
    }
}
