package com.cloud.mpesa.model;

public class Payment {

    private String receipt_number;

    private String phone_number;
    
    private double amount;
    
    private String status;

    public Payment() {}

    public Payment(String receipt_number, String phone_number, double amount, String status) {
        this.receipt_number = receipt_number;
        this.phone_number = phone_number;
        this.amount = amount;
        this.status = status;
    }

    public String getReceiptNumber() {
        return receipt_number;
    }

    public void setReceiptNumber(String receipt_number) {
        this.receipt_number = receipt_number;
    }

    public String getPhoneNumber() {
        return phone_number;
    }

    public void setPhoneNumber(String phone_number) {
        this.phone_number = phone_number;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
