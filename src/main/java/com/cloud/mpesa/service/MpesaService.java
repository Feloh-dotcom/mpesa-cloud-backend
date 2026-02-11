package com.cloud.mpesa.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.logging.Logger;

/**
 * C2B Till Paybill Service - Handles confirmation callbacks from Safaricom
 * This backend RECEIVES payment confirmations, it does NOT initiate STK Push
 */
@Service
public class MpesaService {

    private static final Logger logger = Logger.getLogger(MpesaService.class.getName());

    @Value("${mpesa.short-code}")
    private String shortCode;

    @Value("${mpesa.till-number}")
    private String tillNumber;

    @Value("${mpesa.callback-url}")
    private String callbackUrl;

    @Value("${mpesa.validation-url}")
    private String validationUrl;

    /**
     * Validate callback security - verify the request is from Safaricom
     * In production, implement proper signature verification
     */
    public boolean validateCallbackSignature(String payload) {
        try {
            // In production, verify the request came from Safaricom using IP whitelist
            // Safaricom callback IPs: 196.201.214.0/24 (sandbox)
            // For now, return true - add proper validation based on your security requirements
            logger.info("Validating callback signature");
            return true;
        } catch (Exception e) {
            logger.warning("Callback validation failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Format phone number to standard format (254XXXXXXXXX)
     */
    public String formatPhoneNumber(Object phoneInput) {
        try {
            String phone = phoneInput.toString();
            
            // Remove all non-numeric characters
            phone = phone.replaceAll("[^0-9]", "");
            
            // Convert 0XXXXXXXXX to 254XXXXXXXXX
            if (phone.startsWith("0")) {
                phone = "254" + phone.substring(1);
            }
            // Add 254 if not present
            else if (!phone.startsWith("254")) {
                phone = "254" + phone;
            }
            
            return phone;
        } catch (Exception e) {
            logger.warning("Error formatting phone number: " + e.getMessage());
            return null;
        }
    }

    /**
     * Get configured short code
     */
    public String getShortCode() {
        return shortCode;
    }

    /**
     * Get configured till number
     */
    public String getTillNumber() {
        return tillNumber;
    }

    /**
     * Get callback URL
     */
    public String getCallbackUrl() {
        return callbackUrl;
    }

    /**
     * Get validation URL
     */
    public String getValidationUrl() {
        return validationUrl;
    }
}
