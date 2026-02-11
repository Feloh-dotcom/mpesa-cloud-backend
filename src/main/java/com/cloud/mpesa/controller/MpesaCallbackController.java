package com.cloud.mpesa.controller;

import com.cloud.mpesa.model.Payment;
import com.cloud.mpesa.entity.PaymentEntity;
import com.cloud.mpesa.repository.PaymentRepository;
import com.cloud.mpesa.websocket.PaymentWebSocketHandler;
import com.cloud.mpesa.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Legacy callback endpoint - kept for backward compatibility
 * New implementations should use C2BConfirmationController
 */
@RestController
@RequestMapping("/mpesa")
public class MpesaCallbackController {

    private static final Logger logger = Logger.getLogger(MpesaCallbackController.class.getName());

    private final PaymentRepository repository;
    private final PaymentWebSocketHandler webSocketHandler;
    private final PaymentService paymentService;

    public MpesaCallbackController(PaymentRepository repository,
                                   PaymentWebSocketHandler webSocketHandler,
                                   PaymentService paymentService) {
        this.repository = repository;
        this.webSocketHandler = webSocketHandler;
        this.paymentService = paymentService;
    }

    /**
     * Legacy callback endpoint for STK Push results
     */
    @PostMapping("/callback")
    public ResponseEntity<String> receiveCallback(@RequestBody Map<String, Object> payload) {

        logger.info("Received callback via legacy endpoint");

        try {
            Map<String, Object> body =
                    (Map<String, Object>) payload.get("Body");

            Map<String, Object> stk =
                    (Map<String, Object>) body.get("stkCallback");

            Integer resultCode = (Integer) stk.get("ResultCode");

            if (resultCode == null || resultCode != 0) {
                logger.warning("Payment failed with result code: " + resultCode);
                return ResponseEntity.ok("Payment failed");
            }

            Map<String, Object> meta =
                    (Map<String, Object>) stk.get("CallbackMetadata");

            List<Map<String, Object>> items =
                    (List<Map<String, Object>>) meta.get("Item");

            String receipt = null;
            String phone = null;
            double amount = 0.0;

            for (Map<String, Object> item : items) {
                String name = (String) item.get("Name");

                if ("MpesaReceiptNumber".equals(name)) {
                    receipt = (String) item.get("Value");
                } else if ("PhoneNumber".equals(name)) {
                    phone = item.get("Value").toString();
                } else if ("Amount".equals(name)) {
                    amount = Double.parseDouble(item.get("Value").toString());
                }
            }

            if (receipt == null) {
                logger.warning("Missing receipt number in callback");
                return ResponseEntity.badRequest().body("Missing receipt number");
            }

            // Use payment service to process payment
            paymentService.processPaymentConfirmation(receipt, phone, amount, "DEFAULT", phone);

            logger.info("Payment processed via legacy callback: " + receipt);
            return ResponseEntity.ok("Processed");

        } catch (Exception e) {
            logger.severe("Error in legacy callback: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Invalid callback");
        }
    }
}
