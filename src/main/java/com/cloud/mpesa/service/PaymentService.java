package com.cloud.mpesa.service;

import com.cloud.mpesa.entity.PaymentEntity;
import com.cloud.mpesa.repository.PaymentRepository;
import com.cloud.mpesa.dto.WebSocketNotification;
import com.cloud.mpesa.websocket.PaymentWebSocketHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.logging.Logger;

@Service
public class PaymentService {

    private static final Logger logger = Logger.getLogger(PaymentService.class.getName());
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final PaymentRepository paymentRepository;
    private final PaymentWebSocketHandler webSocketHandler;

    public PaymentService(PaymentRepository paymentRepository,
                         PaymentWebSocketHandler webSocketHandler) {
        this.paymentRepository = paymentRepository;
        this.webSocketHandler = webSocketHandler;
    }

    /**
     * Process and save payment from Safaricom callback
     */
    @Transactional
    public void processPaymentConfirmation(String receiptNumber, String phoneNumber,
                                          Double amount, String tillNumber, String customerName) {
        try {
            // Check if payment already exists
            Optional<PaymentEntity> existingPayment = paymentRepository.findByReceiptNumber(receiptNumber);
            
            PaymentEntity payment;
            if (existingPayment.isPresent()) {
                payment = existingPayment.get();
                logger.info("Updating existing payment: " + receiptNumber);
            } else {
                payment = new PaymentEntity();
                payment.setReceiptNumber(receiptNumber);
                logger.info("Creating new payment: " + receiptNumber);
            }

            payment.setPhoneNumber(phoneNumber);
            payment.setAmount(BigDecimal.valueOf(amount));
            payment.setStatus("CONFIRMED");
            payment.setTillNumber(tillNumber);
            payment.setCustomerName(customerName != null ? customerName : "Unknown");

            paymentRepository.save(payment);
            logger.info("Payment saved successfully: " + receiptNumber);

            // Notify POS via WebSocket
            notifyPaymentConfirmed(payment);

        } catch (Exception e) {
            logger.severe("Error processing payment confirmation: " + e.getMessage());
            throw new RuntimeException("Failed to process payment: " + e.getMessage());
        }
    }

    /**
     * Notify uniCenta POS of confirmed payment via WebSocket
     */
    private void notifyPaymentConfirmed(PaymentEntity payment) {
        try {
            WebSocketNotification notification = new WebSocketNotification(
                    "PAYMENT_CONFIRMED",
                    payment.getReceiptNumber(),
                    payment.getPhoneNumber(),
                    payment.getAmount().doubleValue(),
                    payment.getStatus(),
                    payment.getTillNumber()
            );

            String jsonNotification = objectMapper.writeValueAsString(notification);
            webSocketHandler.notifyPos(jsonNotification);
            
            logger.info("WebSocket notification sent for payment: " + payment.getReceiptNumber());

        } catch (Exception e) {
            logger.severe("Error sending WebSocket notification: " + e.getMessage());
        }
    }

    /**
     * Get payment by receipt number
     */
    public Optional<PaymentEntity> getPaymentByReceiptNumber(String receiptNumber) {
        return paymentRepository.findByReceiptNumber(receiptNumber);
    }

    /**
     * Mark payment as failed
     */
    @Transactional
    public void markPaymentAsFailed(String receiptNumber, String reason) {
        Optional<PaymentEntity> payment = paymentRepository.findByReceiptNumber(receiptNumber);
        
        if (payment.isPresent()) {
            PaymentEntity entity = payment.get();
            entity.setStatus("FAILED");
            paymentRepository.save(entity);
            
            logger.warning("Payment marked as failed: " + receiptNumber + " - Reason: " + reason);
        }
    }

    /**
     * Get payment history for till
     */
    public java.util.List<PaymentEntity> getPaymentHistoryForTill(String tillNumber) {
        return paymentRepository.findByTillNumber(tillNumber);
    }

    /**
     * Get all confirmed payments for till
     */
    public java.util.List<PaymentEntity> getConfirmedPaymentsForTill(String tillNumber) {
        return paymentRepository.findByTillNumberAndStatus(tillNumber, "CONFIRMED");
    }
}
