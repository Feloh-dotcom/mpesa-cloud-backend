package com.cloud.mpesa.controller;

import com.cloud.mpesa.service.MpesaService;
import com.cloud.mpesa.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * C2B Till Paybill Confirmation Controller
 * 
 * This controller receives payment confirmations from Safaricom
 * when customers make Paybill payments using their phone
 * 
 * Flow:
 * Customer initiates payment → Safaricom processes → Sends confirmation to this endpoint
 * → Backend saves to database → WebSocket notifies uniCenta POS
 */
@RestController
@RequestMapping("/api/mpesa")
public class C2BConfirmationController {

    private static final Logger logger = Logger.getLogger(C2BConfirmationController.class.getName());

    private final MpesaService mpesaService;
    private final PaymentService paymentService;

    public C2BConfirmationController(MpesaService mpesaService, PaymentService paymentService) {
        this.mpesaService = mpesaService;
        this.paymentService = paymentService;
    }

    /**
     * Safaricom C2B Paybill Confirmation Endpoint
     * 
     * Receives payment confirmation when customer completes Paybill payment
     * 
     * Flow:
     * Customer Phone → Till Number Payment (customer initiates)
     *        ↓
     * Safaricom validates → HTTP POST (Confirmation)
     *        ↓
     * Spring Boot Backend → This endpoint
     *        ↓
     * Save to MySQL → Match Payment
     *        ↓
     * WebSocket Event → uniCenta POS → Popup Update → Sale Completed
     */
    @PostMapping("/c2b/confirmation")
    public ResponseEntity<Map<String, String>> receiveC2BConfirmation(@RequestBody Map<String, Object> payload) {
        logger.info("Received C2B Paybill confirmation from Safaricom");

        Map<String, String> response = new HashMap<>();

        try {
            // Validate callback signature (Safaricom must be the sender)
            if (!mpesaService.validateCallbackSignature(payload.toString())) {
                logger.warning("Invalid callback signature - not from Safaricom");
                response.put("ResultCode", "1");
                response.put("ResultDesc", "Invalid callback");
                return ResponseEntity.badRequest().body(response);
            }

            // Extract payment confirmation data from Safaricom payload
            String transactionType = (String) payload.get("TransactionType");
            String transId = (String) payload.get("TransID");
            Double transAmount = ((Number) payload.get("TransAmount")).doubleValue();
            String phoneNumber = (String) payload.get("MSISDN");
            String tillNumber = (String) payload.get("BillRefNumber");
            String businessName = (String) payload.get("BusinessName");

            // Validate extracted data
            if (transId == null || transAmount == null || phoneNumber == null) {
                logger.warning("Missing critical payment data in callback");
                response.put("ResultCode", "1");
                response.put("ResultDesc", "Missing payment data");
                return ResponseEntity.badRequest().body(response);
            }

            // Format phone number to standard format (254XXXXXXXXX)
            String formattedPhone = mpesaService.formatPhoneNumber(phoneNumber);
            if (formattedPhone == null) {
                logger.warning("Invalid phone number format: " + phoneNumber);
                response.put("ResultCode", "1");
                response.put("ResultDesc", "Invalid phone number");
                return ResponseEntity.badRequest().body(response);
            }

            // Use till number from callback, or default if not provided
            if (tillNumber == null || tillNumber.isEmpty()) {
                tillNumber = mpesaService.getTillNumber();
                logger.info("Using default till number: " + tillNumber);
            }

            logger.info("Processing C2B Paybill confirmation - " +
                    "TransID: " + transId +
                    ", Amount: " + transAmount +
                    ", Phone: " + formattedPhone +
                    ", Till: " + tillNumber);

            // Process and save payment to MySQL database
            String customerName = businessName != null ? businessName : formattedPhone;
            paymentService.processPaymentConfirmation(transId, formattedPhone, transAmount, tillNumber, customerName);

            logger.info("Payment confirmed and saved - Transaction: " + transId +
                    " | WebSocket notification sent to uniCenta POS");

            // Return success response to Safaricom
            response.put("ResultCode", "0");
            response.put("ResultDesc", "Accepted");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.severe("Error processing C2B confirmation: " + e.getMessage());
            e.printStackTrace();

            response.put("ResultCode", "1");
            response.put("ResultDesc", "Internal server error");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Validation Endpoint
     * Safaricom can call this to validate the callback URL before sending confirmations
     */
    @PostMapping("/c2b/validation")
    public ResponseEntity<Map<String, String>> validatePayment(@RequestBody Map<String, Object> payload) {
        logger.info("Validation request received");

        try {
            // Extract validation data
            String transactionType = (String) payload.get("TransactionType");
            String transId = (String) payload.get("TransID");
            String phoneNumber = (String) payload.get("MSISDN");
            Double transAmount = ((Number) payload.get("TransAmount")).doubleValue();

            logger.info("Validating transaction - ID: " + transId + 
                       ", Amount: " + transAmount +
                       ", Phone: " + phoneNumber);

            // Check if payment already exists (duplicate prevention)
            if (paymentService.getPaymentByReceiptNumber(transId).isPresent()) {
                logger.warning("Duplicate payment detected: " + transId);
                Map<String, String> response = new HashMap<>();
                response.put("ResultCode", "0");
                response.put("ResultDesc", "Accepted");
                return ResponseEntity.ok(response);
            }

            // Validate amount is reasonable (add your business logic)
            if (transAmount <= 0) {
                logger.warning("Invalid amount: " + transAmount);
                Map<String, String> response = new HashMap<>();
                response.put("ResultCode", "1");
                response.put("ResultDesc", "Invalid amount");
                return ResponseEntity.ok(response);
            }

            // Accept the payment for processing
            Map<String, String> response = new HashMap<>();
            response.put("ResultCode", "0");
            response.put("ResultDesc", "Validation successful");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.severe("Error in validation: " + e.getMessage());
            Map<String, String> response = new HashMap<>();
            response.put("ResultCode", "1");
            response.put("ResultDesc", "Validation failed");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * API Status Endpoint
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, String>> apiStatus() {
        Map<String, String> status = new HashMap<>();
        status.put("service", "M-Pesa C2B Paybill Backend");
        status.put("status", "RUNNING");
        status.put("version", "1.0.0");
        status.put("mode", "C2B Till Paybill (Confirmation Only)");
        status.put("shortCode", mpesaService.getShortCode());
        status.put("tillNumber", mpesaService.getTillNumber());
        return ResponseEntity.ok(status);
    }

    /**
     * Get payment status by transaction ID
     */
    @GetMapping("/payment/{transactionId}")
    public ResponseEntity<?> getPaymentStatus(@PathVariable String transactionId) {
        logger.info("Retrieving payment status for transaction: " + transactionId);

        try {
            var payment = paymentService.getPaymentByReceiptNumber(transactionId);

            if (payment.isPresent()) {
                return ResponseEntity.ok(payment.get());
            } else {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Payment not found");
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            logger.severe("Error retrieving payment: " + e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", "Internal server error");
            return ResponseEntity.internalServerError().body(error);
        }
    }

    /**
     * Get payment history for till
     */
    @GetMapping("/till/{tillNumber}/payments")
    public ResponseEntity<?> getTillPayments(@PathVariable String tillNumber) {
        logger.info("Retrieving payments for till: " + tillNumber);

        try {
            var payments = paymentService.getPaymentHistoryForTill(tillNumber);
            return ResponseEntity.ok(payments);
        } catch (Exception e) {
            logger.severe("Error retrieving till payments: " + e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", "Internal server error");
            return ResponseEntity.internalServerError().body(error);
        }
    }
}
