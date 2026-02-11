package com.cloud.mpesa.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Sales response DTO - For dashboard to view sales
 */
public class SalesResponse {
    private Long id;
    private String saleId;
    private BigDecimal totalAmount;
    private Integer itemsCount;
    private String paymentMethod;
    private String customerName;
    private String phoneNumber;
    private String tillId;
    private String terminalId;
    private String operatorId;
    private String itemNames;
    private String itemsJson;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public SalesResponse() {}

    public SalesResponse(Long id, String saleId, BigDecimal totalAmount, Integer itemsCount,
                       String paymentMethod, String tillId, LocalDateTime createdAt) {
        this.id = id;
        this.saleId = saleId;
        this.totalAmount = totalAmount;
        this.itemsCount = itemsCount;
        this.paymentMethod = paymentMethod;
        this.tillId = tillId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getItemNames() {
        return itemNames;
    }

    public void setItemNames(String itemNames) {
        this.itemNames = itemNames;
    }

    public String getItemsJson() {
        return itemsJson;
    }

    public void setItemsJson(String itemsJson) {
        this.itemsJson = itemsJson;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "SalesResponse{" +
                "id=" + id +
                ", saleId='" + saleId + '\'' +
                ", totalAmount=" + totalAmount +
                ", paymentMethod='" + paymentMethod + '\'' +
            ", itemNames='" + itemNames + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
