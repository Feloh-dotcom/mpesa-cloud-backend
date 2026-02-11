package com.cloud.mpesa.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.CloseStatus;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.logging.Logger;

@Component
public class PaymentWebSocketHandler extends TextWebSocketHandler {

    private static final Logger logger = Logger.getLogger(PaymentWebSocketHandler.class.getName());
    private final Set<WebSocketSession> sessions = new CopyOnWriteArraySet<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
        logger.info("WebSocket connection established. Total sessions: " + sessions.size());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session);
        logger.info("WebSocket connection closed. Total sessions: " + sessions.size());
    }

    /**
     * Notify all connected POS clients of payment confirmation
     * Sends JSON formatted notification for uniCenta to process
     */
    public void notifyPos(String message) {
        if (sessions.isEmpty()) {
            logger.warning("No active WebSocket sessions to notify");
            return;
        }

        logger.info("Sending notification to " + sessions.size() + " connected POS clients");

        for (WebSocketSession session : sessions) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(message));
                    logger.info("Notification sent to session: " + session.getId());
                }
            } catch (Exception e) {
                logger.warning("Error sending WebSocket message to session " + session.getId() + ": " + e.getMessage());
                sessions.remove(session);
            }
        }
    }

    /**
     * Broadcast payment confirmation to all POS terminals
     */
    public void broadcastPaymentConfirmation(String receiptNumber, Double amount, String phoneNumber, String status) {
        String message = "{" +
                "\"eventType\":\"PAYMENT_CONFIRMED\"," +
                "\"receiptNumber\":\"" + receiptNumber + "\"," +
                "\"amount\":" + amount + "," +
                "\"phoneNumber\":\"" + phoneNumber + "\"," +
                "\"status\":\"" + status + "\"," +
                "\"timestamp\":\"" + java.time.LocalDateTime.now() + "\"" +
                "}";
        
        notifyPos(message);
    }

    /**
     * Get number of active connections
     */
    public int getActiveConnections() {
        return sessions.size();
    }
}
