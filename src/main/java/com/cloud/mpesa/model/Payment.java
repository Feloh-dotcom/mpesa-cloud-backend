package com.cloud.mpesa.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Payment {

    @Id
    private String receiptNumber;

    private String phoneNumber;
    private double amount;
    private String status;

    public Payment() {}

    public Payment(String receiptNumber, String phoneNumber, double amount, String status) {
        this.receiptNumber = receiptNumber;
        this.phoneNumber = phoneNumber;
        this.amount = amount;
        this.status = status;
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

    public double getAmount() {
        return amount;
    }

    public String getStatus() {
        return status;
    }
}
