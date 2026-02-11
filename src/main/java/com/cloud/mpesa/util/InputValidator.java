package com.cloud.mpesa.util;

import java.util.regex.Pattern;

/**
 * Input Validation Utility
 * Sanitizes and validates user input to prevent injection attacks
 * and data integrity issues
 */
public class InputValidator {

    // Regex patterns
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,50}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern PHONE_NUMBER_PATTERN = Pattern.compile("^254[0-9]{9}$|^[+]?254[0-9]{9}$");
    private static final Pattern TILL_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,50}$");
    private static final Pattern TERMINAL_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,50}$");
    private static final Pattern OPERATOR_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,50}$");

    // Maximum lengths
    private static final int MAX_USERNAME_LENGTH = 50;
    private static final int MAX_PASSWORD_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 255;
    private static final int MAX_PHONE_LENGTH = 15;
    private static final int MAX_NAME_LENGTH = 255;
    private static final int MAX_TILL_ID_LENGTH = 50;
    private static final int MAX_TERMINAL_ID_LENGTH = 50;
    private static final int MAX_OPERATOR_ID_LENGTH = 50;
    private static final int MAX_NOTE_LENGTH = 1000;

    /**
     * Validate username
     * Must be 3-50 characters, alphanumeric and underscore only
     */
    public static boolean isValidUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        return username.length() >= 3 && 
               username.length() <= MAX_USERNAME_LENGTH && 
               USERNAME_PATTERN.matcher(username).matches();
    }

    /**
     * Validate password
     * Must be at least 6 characters
     */
    public static boolean isValidPassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            return false;
        }
        return password.length() >= 6 && password.length() <= MAX_PASSWORD_LENGTH;
    }

    /**
     * Validate email format
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        return email.length() <= MAX_EMAIL_LENGTH && 
               EMAIL_PATTERN.matcher(email).matches();
    }

    /**
     * Validate phone number (Kenya format)
     * Accepts: 254XXXXXXXXX or +254XXXXXXXXX
     */
    public static boolean isValidPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            return false;
        }
        String normalized = phoneNumber.trim();
        return normalized.length() <= MAX_PHONE_LENGTH && 
               PHONE_NUMBER_PATTERN.matcher(normalized).matches();
    }

    /**
     * Validate Till ID
     */
    public static boolean isValidTillId(String tillId) {
        if (tillId == null || tillId.trim().isEmpty()) {
            return false;
        }
        return tillId.length() <= MAX_TILL_ID_LENGTH && 
               TILL_ID_PATTERN.matcher(tillId).matches();
    }

    /**
     * Validate Terminal ID
     */
    public static boolean isValidTerminalId(String terminalId) {
        if (terminalId == null) {
            return true; // Optional field
        }
        return terminalId.length() <= MAX_TERMINAL_ID_LENGTH && 
               TERMINAL_ID_PATTERN.matcher(terminalId).matches();
    }

    /**
     * Validate Operator ID
     */
    public static boolean isValidOperatorId(String operatorId) {
        if (operatorId == null) {
            return true; // Optional field
        }
        return operatorId.length() <= MAX_OPERATOR_ID_LENGTH && 
               OPERATOR_ID_PATTERN.matcher(operatorId).matches();
    }

    /**
     * Sanitize text input to prevent XSS
     * Removes dangerous characters
     */
    public static String sanitizeText(String input, int maxLength) {
        if (input == null || input.trim().isEmpty()) {
            return "";
        }

        String sanitized = input.trim();

        // Limit length
        if (sanitized.length() > maxLength) {
            sanitized = sanitized.substring(0, maxLength);
        }

        // Remove potentially dangerous characters
        sanitized = sanitized.replaceAll("[<>\"'`;\\\\]", "");

        return sanitized;
    }

    /**
     * Sanitize customer name
     */
    public static String sanitizeName(String name) {
        return sanitizeText(name, MAX_NAME_LENGTH);
    }

    /**
     * Sanitize notes
     */
    public static String sanitizeNotes(String notes) {
        return sanitizeText(notes, MAX_NOTE_LENGTH);
    }

    /**
     * Validate Sale ID format
     * Should be unique identifier from POS (alphanumeric, no special chars)
     */
    public static boolean isValidSaleId(String saleId) {
        if (saleId == null || saleId.trim().isEmpty()) {
            return false;
        }
        return saleId.matches("^[a-zA-Z0-9_-]{1,100}$");
    }

    /**
     * Validate payment method
     */
    public static boolean isValidPaymentMethod(String method) {
        if (method == null || method.trim().isEmpty()) {
            return false;
        }
        return method.matches("^(CASH|CARD|M_PESA|MOBILE_MONEY|CHEQUE|OTHER)$");
    }
}
