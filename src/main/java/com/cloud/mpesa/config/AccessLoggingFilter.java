package com.cloud.mpesa.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Access Logging Filter
 * Logs all API access attempts for monitoring and auditing
 * Tracks authentication success/failure and suspicious activities
 */
@Component
public class AccessLoggingFilter extends OncePerRequestFilter {

    private static final Logger accessLogger = Logger.getLogger("access-audit");
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    @Value("${access-log.enabled:true}")
    private boolean accessLogEnabled;

    public AccessLoggingFilter() {
        try {
            // Configure separate logger for access logs
            FileHandler fileHandler = new FileHandler("logs/access-audit.log", 10485760, 30, true);
            fileHandler.setFormatter(new SimpleFormatter() {
                @Override
                public synchronized String format(java.util.logging.LogRecord record) {
                    return String.format("[%s] %s%n", 
                        LocalDateTime.now().format(formatter), 
                        record.getMessage());
                }
            });
            accessLogger.addHandler(fileHandler);
            accessLogger.setLevel(java.util.logging.Level.INFO);
        } catch (IOException e) {
            System.err.println("Failed to setup access log: " + e.getMessage());
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // Skip logging for CORS preflight requests (OPTIONS)
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!accessLogEnabled) {
            filterChain.doFilter(request, response);
            return;
        }

        long startTime = System.currentTimeMillis();
        String requestId = generateRequestId();

        // Get client info
        String clientIp = getClientIp(request);
        String terminalId = request.getHeader("X-Terminal-ID");
        String apiKey = request.getHeader("X-API-Key");
        String authorization = request.getHeader("Authorization");
        String method = request.getMethod();
        String path = request.getRequestURI();
        String queryString = request.getQueryString();

        // Log request start
        logAccessAttempt(requestId, clientIp, terminalId, method, path, queryString, authorization != null || apiKey != null, "REQUEST_RECEIVED");

        try {
            filterChain.doFilter(request, response);

            // Log request completion
            long duration = System.currentTimeMillis() - startTime;
            int status = response.getStatus();
            logAccessCompletion(requestId, clientIp, terminalId, method, path, status, duration, "SUCCESS");

            // Alert on suspicious status codes
            if (status >= 400) {
                logSecurityEvent(requestId, clientIp, terminalId, "FAILED_REQUEST", "Status: " + status);
            }

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            logAccessCompletion(requestId, clientIp, terminalId, method, path, 500, duration, "ERROR");
            logSecurityEvent(requestId, clientIp, terminalId, "REQUEST_ERROR", e.getMessage());
            throw e;
        }
    }

    /**
     * Log access attempt
     */
    private void logAccessAttempt(String requestId, String clientIp, String terminalId, 
                                 String method, String path, String queryString, 
                                 boolean authenticated, String status) {
        String message = String.format(
            "REQUEST_ID=%s | CLIENT_IP=%s | TERMINAL=%s | AUTH=%s | METHOD=%s | PATH=%s | QUERY=%s | STATUS=%s",
            requestId, clientIp, terminalId != null ? terminalId : "NONE", 
            authenticated ? "YES" : "NO", method, path, 
            queryString != null ? queryString : "", status
        );
        accessLogger.info(message);
    }

    /**
     * Log request completion
     */
    private void logAccessCompletion(String requestId, String clientIp, String terminalId,
                                    String method, String path, int status, long duration, String result) {
        String message = String.format(
            "REQUEST_ID=%s | COMPLETION | CLIENT_IP=%s | TERMINAL=%s | METHOD=%s | PATH=%s | STATUS=%d | DURATION=%dms | RESULT=%s",
            requestId, clientIp, terminalId != null ? terminalId : "NONE", method, path, status, duration, result
        );
        accessLogger.info(message);
    }

    /**
     * Log security events (failed auth, rate limits, suspicious activity)
     */
    private void logSecurityEvent(String requestId, String clientIp, String terminalId, String eventType, String details) {
        String message = String.format(
            "SECURITY_EVENT | REQUEST_ID=%s | EVENT_TYPE=%s | CLIENT_IP=%s | TERMINAL=%s | DETAILS=%s | TIMESTAMP=%s",
            requestId, eventType, clientIp, terminalId != null ? terminalId : "NONE", 
            details, LocalDateTime.now().format(formatter)
        );
        accessLogger.warning(message);
    }

    /**
     * Get client IP address (handles proxies)
     */
    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }

    /**
     * Generate unique request ID for tracing
     */
    private String generateRequestId() {
        return "REQ-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }
}
