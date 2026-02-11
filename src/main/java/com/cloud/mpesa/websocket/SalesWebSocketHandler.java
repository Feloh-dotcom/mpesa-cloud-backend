package com.cloud.mpesa.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.CloseStatus;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.logging.Logger;

/**
 * Sales WebSocket Handler
 * Broadcasts real-time sales updates to all connected dashboard clients
 * Independent from M-Pesa WebSocket handler
 */
@Component
public class SalesWebSocketHandler extends TextWebSocketHandler {

    private static final Logger logger = Logger.getLogger(SalesWebSocketHandler.class.getName());
    private final Set<WebSocketSession> dashboardSessions = new CopyOnWriteArraySet<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        dashboardSessions.add(session);
        logger.info("Dashboard WebSocket connection established. Total: " + dashboardSessions.size());
        
        // Send welcome message
        try {
            session.sendMessage(new TextMessage("{\"type\":\"CONNECTED\",\"message\":\"Connected to sales dashboard\"}"));
        } catch (Exception e) {
            logger.warning("Error sending welcome message: " + e.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        dashboardSessions.remove(session);
        logger.info("Dashboard WebSocket connection closed. Total: " + dashboardSessions.size());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        logger.info("Received message from dashboard: " + payload);
        
        // Handle any incoming messages from dashboard (e.g., ping/pong)
        if (payload.contains("ping")) {
            session.sendMessage(new TextMessage("{\"type\":\"PONG\"}"));
        }
    }

    /**
     * Broadcast new sale to all connected dashboard clients
     */
    public void broadcastSale(String saleJson) {
        if (dashboardSessions.isEmpty()) {
            logger.info("No active dashboard connections to broadcast sale");
            return;
        }

        String message = "{\"type\":\"SALE_UPDATE\",\"data\":" + saleJson + "}";
        
        for (WebSocketSession session : dashboardSessions) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(message));
                    logger.info("Sale broadcasted to dashboard session: " + session.getId());
                }
            } catch (Exception e) {
                logger.warning("Error broadcasting to session " + session.getId() + ": " + e.getMessage());
                dashboardSessions.remove(session);
            }
        }
    }

    /**
     * Broadcast any message to all connected dashboard clients
     */
    public void broadcastMessage(String messageJson) {
        for (WebSocketSession session : dashboardSessions) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(messageJson));
                }
            } catch (Exception e) {
                logger.warning("Error broadcasting message: " + e.getMessage());
                dashboardSessions.remove(session);
            }
        }
    }

    /**
     * Get number of active dashboard connections
     */
    public int getActiveConnections() {
        return dashboardSessions.size();
    }
}
