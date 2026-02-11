package com.cloud.mpesa.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final PaymentWebSocketHandler paymentHandler;
    private final SalesWebSocketHandler salesHandler;

    public WebSocketConfig(PaymentWebSocketHandler paymentHandler, SalesWebSocketHandler salesHandler) {
        this.paymentHandler = paymentHandler;
        this.salesHandler = salesHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // M-Pesa payment notifications for POS
        registry.addHandler(paymentHandler, "/ws/payments")
                .setAllowedOrigins("*");
        
        // Sales dashboard real-time updates
        registry.addHandler(salesHandler, "/ws/dashboard")
                .setAllowedOrigins("*");
    }
}
