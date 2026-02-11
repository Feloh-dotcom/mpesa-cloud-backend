package com.cloud.mpesa.dto;

public class C2BPaymentResponse {

    private String status;
    private String message;
    private String receiptNumber;
    private String transactionId;

    public C2BPaymentResponse() {}

    public C2BPaymentResponse(String status, String message) {
        this.status = status;
        this.message = message;
    }

    public C2BPaymentResponse(String status, String message, String receiptNumber, String transactionId) {
        this.status = status;
        this.message = message;
        this.receiptNumber = receiptNumber;
        this.transactionId = transactionId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }
}
