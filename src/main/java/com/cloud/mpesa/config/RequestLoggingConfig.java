package com.cloud.mpesa.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Enumeration;
import java.util.StringJoiner;

/**
 * Request/Response Logging Configuration
 * 
 * Logs all incoming HTTP requests for:
 * - Debugging POS terminal communication
 * - Monitoring API usage patterns
 * - Auditing transaction requests
 * - Performance analysis
 */
@Slf4j
@Component
public class RequestLoggingConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RequestLoggingInterceptor());
    }

    /**
     * Interceptor that logs all incoming requests and outgoing responses
     */
    public static class RequestLoggingInterceptor implements HandlerInterceptor {

        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
            long startTime = System.currentTimeMillis();
            request.setAttribute("startTime", startTime);

            // Skip logging for static resources and health checks
            String path = request.getRequestURI();
            if (isLoggable(path)) {
                logRequest(request);
            }

            return true;
        }

        @Override
        public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
            String path = request.getRequestURI();
            if (isLoggable(path)) {
                long startTime = (Long) request.getAttribute("startTime");
                long duration = System.currentTimeMillis() - startTime;
                
                logResponse(request, response, duration, ex);
            }
        }

        /**
         * Log incoming request details
         */
        private void logRequest(HttpServletRequest request) {
            String method = request.getMethod();
            String path = request.getRequestURI();
            String clientIP = getClientIP(request);
            String queryString = request.getQueryString();

            String logMessage = String.format(
                "📥 INCOMING REQUEST | Method: %s | Path: %s | IP: %s | Query: %s",
                method,
                path,
                clientIP,
                queryString != null ? queryString : "none"
            );

            log.info(logMessage);

            // Log headers for POS requests
            if (isPOSRequest(clientIP)) {
                String headers = getHeadersAsString(request);
                log.debug("🔧 POS TERMINAL HEADERS | IP: {} | Headers: {}", clientIP, headers);
            }

            // Log request content type
            String contentType = request.getContentType();
            if (contentType != null) {
                log.debug("📦 Request Content-Type: {}", contentType);
            }
        }

        /**
         * Log outgoing response details
         */
        private void logResponse(HttpServletRequest request, HttpServletResponse response, long duration, Exception ex) {
            String method = request.getMethod();
            String path = request.getRequestURI();
            int status = response.getStatus();
            String clientIP = getClientIP(request);

            // Determine status emoji
            String statusEmoji = status >= 500 ? "❌" : status >= 400 ? "⚠️" : status >= 300 ? "↩️" : "✅";

            String logMessage = String.format(
                "%s RESPONSE | Status: %d | Method: %s | Path: %s | IP: %s | Duration: %dms",
                statusEmoji,
                status,
                method,
                path,
                clientIP,
                duration
            );

            if (status >= 400) {
                log.warn(logMessage);
                if (isPOSRequest(clientIP)) {
                    log.error("🚨 POS TERMINAL ERROR | IP: {} | Status: {} | Error: {}", 
                        clientIP, status, ex != null ? ex.getMessage() : "Unknown");
                }
            } else {
                log.info(logMessage);
            }

            // Log slow requests
            if (duration > 1000) {
                log.warn("⏱️ SLOW REQUEST | Duration: {}ms | Path: {} | IP: {}", duration, path, clientIP);
            }
        }

        /**
         * Check if request should be logged
         */
        private boolean isLoggable(String path) {
            // Skip static resources
            if (path.contains("/static/") || path.endsWith(".css") || path.endsWith(".js")) {
                return false;
            }
            // Skip health checks
            if (path.contains("/health") && !path.contains("/api/health")) {
                return false;
            }
            // Skip actuator endpoints
            if (path.contains("/actuator/")) {
                return false;
            }
            return true;
        }

        /**
         * Check if request is from POS terminal (private network)
         */
        private boolean isPOSRequest(String clientIP) {
            return clientIP.startsWith("192.168.") || 
                   clientIP.startsWith("10.") || 
                   clientIP.startsWith("172.16.") || 
                   clientIP.startsWith("172.17.") || 
                   clientIP.startsWith("172.18.") || 
                   clientIP.startsWith("172.19.") || 
                   clientIP.startsWith("172.20.") || 
                   clientIP.startsWith("172.21.") || 
                   clientIP.startsWith("172.22.") || 
                   clientIP.startsWith("172.23.") || 
                   clientIP.startsWith("172.24.") || 
                   clientIP.startsWith("172.25.") || 
                   clientIP.startsWith("172.26.") || 
                   clientIP.startsWith("172.27.") || 
                   clientIP.startsWith("172.28.") || 
                   clientIP.startsWith("172.29.") || 
                   clientIP.startsWith("172.30.") || 
                   clientIP.startsWith("172.31.");
        }

        /**
         * Extract client IP address from request
         */
        private String getClientIP(HttpServletRequest request) {
            // Check X-Forwarded-For header (proxy)
            String xForwardedFor = request.getHeader("X-Forwarded-For");
            if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
                return xForwardedFor.split(",")[0].trim();
            }

            // Check X-Real-IP header (nginx)
            String xRealIP = request.getHeader("X-Real-IP");
            if (xRealIP != null && !xRealIP.isEmpty()) {
                return xRealIP;
            }

            // Default to remote address
            return request.getRemoteAddr();
        }

        /**
         * Convert request headers to readable string
         */
        private String getHeadersAsString(HttpServletRequest request) {
            StringJoiner joiner = new StringJoiner(", ");
            
            Enumeration<String> headerNames = request.getHeaderNames();
            while (headerNames.hasMoreElements()) {
                String headerName = headerNames.nextElement();
                // Skip sensitive headers
                if (!isSensitiveHeader(headerName)) {
                    String headerValue = request.getHeader(headerName);
                    joiner.add(headerName + ": " + headerValue);
                }
            }

            return joiner.toString();
        }

        /**
         * Check if header contains sensitive information
         */
        private boolean isSensitiveHeader(String headerName) {
            String lowerName = headerName.toLowerCase();
            return lowerName.contains("authorization") ||
                   lowerName.contains("password") ||
                   lowerName.contains("token") ||
                   lowerName.contains("secret");
        }
    }
}
