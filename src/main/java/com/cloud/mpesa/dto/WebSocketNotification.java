package com.cloud.mpesa.dto;

import java.time.LocalDateTime;

public class WebSocketNotification {

    private String eventType;
    private String receiptNumber;
    private String phoneNumber;
    private Double amount;
    private String status;
    private String tillNumber;
    private LocalDateTime timestamp;

    public WebSocketNotification() {}

    public WebSocketNotification(String eventType, String receiptNumber, String phoneNumber, 
                                  Double amount, String status, String tillNumber) {
        this.eventType = eventType;
        this.receiptNumber = receiptNumber;
        this.phoneNumber = phoneNumber;
        this.amount = amount;
        this.status = status;
        this.tillNumber = tillNumber;
        this.timestamp = LocalDateTime.now();
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTillNumber() {
        return tillNumber;
    }

    public void setTillNumber(String tillNumber) {
        this.tillNumber = tillNumber;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
