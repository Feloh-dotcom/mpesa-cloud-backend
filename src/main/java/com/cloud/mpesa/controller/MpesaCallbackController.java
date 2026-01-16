package com.cloud.mpesa.controller;

import com.cloud.mpesa.model.Payment;
import com.cloud.mpesa.repository.PaymentRepository;
import com.cloud.mpesa.websocket.PaymentWebSocketHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/mpesa")
public class MpesaCallbackController {

    private final PaymentRepository repository;
    private final PaymentWebSocketHandler webSocketHandler;

    public MpesaCallbackController(PaymentRepository repository,
                                   PaymentWebSocketHandler webSocketHandler) {
        this.repository = repository;
        this.webSocketHandler = webSocketHandler;
    }

    @PostMapping("/callback")
    public ResponseEntity<String> receiveCallback(@RequestBody Map<String, Object> payload) {

        try {
            Map<String, Object> body =
                    (Map<String, Object>) payload.get("Body");

            Map<String, Object> stk =
                    (Map<String, Object>) body.get("stkCallback");

            Integer resultCode = (Integer) stk.get("ResultCode");

            if (resultCode == null || resultCode != 0) {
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
                return ResponseEntity.badRequest().body("Missing receipt number");
            }

            Payment payment = new Payment(receipt, phone, amount, "CONFIRMED");
            repository.save(payment);

            // Notify uniCenta POS via WebSocket
            webSocketHandler.notifyPos(
                    "PAYMENT_CONFIRMED|" + receipt + "|" + amount
            );

            return ResponseEntity.ok("Processed");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Invalid callback");
        }
    }
}
