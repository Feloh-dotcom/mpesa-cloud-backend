package com.cloud.mpesa.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Rate Limiting Filter
 * Implements token bucket algorithm to rate limit POS requests
 * Prevents abuse and DDoS attacks
 * 
 * No external dependencies - uses built-in Java concurrency utilities
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Logger logger = Logger.getLogger(RateLimitingFilter.class.getName());

    @Value("${ratelimit.pos.requests-per-minute:120}")
    private int posRequestsPerMinute;

    @Value("${ratelimit.enabled:true}")
    private boolean rateLimitEnabled;

    // Store rate limit buckets per client
    private final Map<String, ClientBucket> bucketCache = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // Only apply rate limiting to POS endpoints
        String requestPath = request.getRequestURI();
        boolean isPosSales = requestPath.contains("/api/sales/receive") || requestPath.contains("/api/sales/submit");

        if (!rateLimitEnabled || !isPosSales) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String clientIdentifier = getClientIdentifier(request);
            ClientBucket bucket = getBucket(clientIdentifier);

            if (bucket.tryConsume()) {
                // Request allowed
                long remaining = bucket.getTokensRemaining();
                response.addHeader("X-RateLimit-Remaining", String.valueOf(remaining));
                filterChain.doFilter(request, response);
                logger.info("POS request allowed from: " + clientIdentifier);
            } else {
                // Rate limit exceeded
                long secondsToWait = bucket.getSecondsUntilReset();
                response.setStatus(429); // TOO_MANY_REQUESTS
                response.setContentType("application/json");
                response.addHeader("X-RateLimit-Retry-After", String.valueOf(secondsToWait));
                response.getWriter().write(
                    "{\"status\":\"ERROR\",\"message\":\"Rate limit exceeded. Retry after " + secondsToWait + " seconds\",\"timestamp\":" + System.currentTimeMillis() + "}"
                );
                logger.warning("Rate limit exceeded for: " + clientIdentifier + " | Retry after " + secondsToWait + "s");
            }
        } catch (Exception e) {
            logger.severe("Error in rate limiting filter: " + e.getMessage());
            filterChain.doFilter(request, response);
        }
    }

    /**
     * Get or create rate limit bucket for client
     */
    private ClientBucket getBucket(String clientIdentifier) {
        return bucketCache.computeIfAbsent(clientIdentifier, key -> {
            return new ClientBucket(posRequestsPerMinute);
        });
    }

    /**
     * Get unique client identifier (Terminal ID > API Key > IP)
     */
    private String getClientIdentifier(HttpServletRequest request) {
        // Try to get Terminal ID from header
        String terminalId = request.getHeader("X-Terminal-ID");
        if (terminalId != null && !terminalId.isEmpty()) {
            return terminalId;
        }

        // Try to get Terminal ID from API Key
        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isEmpty()) {
            // Extract terminal ID from API key format: TERM-001-KEY-xyz
            if (apiKey.contains("-KEY-")) {
                return apiKey.substring(0, apiKey.indexOf("-KEY-"));
            }
            return apiKey;
        }

        // Fall back to IP address
        String clientIp = request.getHeader("X-Forwarded-For");
        if (clientIp == null || clientIp.isEmpty()) {
            clientIp = request.getRemoteAddr();
        } else {
            // Get first IP in case of multiple proxies
            clientIp = clientIp.split(",")[0].trim();
        }
        return clientIp;
    }

    /**
     * Clear rate limit bucket for a client (admin use)
     */
    public void clearBucket(String clientIdentifier) {
        bucketCache.remove(clientIdentifier);
        logger.info("Rate limit bucket cleared for: " + clientIdentifier);
    }

    /**
     * Clear all rate limit buckets (admin use)
     */
    public void clearAllBuckets() {
        bucketCache.clear();
        logger.warning("All rate limit buckets cleared");
    }

    /**
     * Token Bucket implementation for rate limiting
     * Tracks tokens and refills based on time elapsed
     */
    private static class ClientBucket {
        private final int maxTokens;
        private final long refillIntervalMs = 60000; // 1 minute
        private long tokens;
        private long lastRefillTime;

        public ClientBucket(int maxTokens) {
            this.maxTokens = maxTokens;
            this.tokens = maxTokens;
            this.lastRefillTime = System.currentTimeMillis();
        }

        /**
         * Try to consume one token
         * Refills tokens based on time elapsed
         */
        public synchronized boolean tryConsume() {
            refillTokens();
            
            if (tokens > 0) {
                tokens--;
                return true;
            }
            
            return false;
        }

        /**
         * Refill tokens based on time elapsed since last refill
         */
        private void refillTokens() {
            long now = System.currentTimeMillis();
            long timeSinceLastRefill = now - lastRefillTime;
            
            // If enough time has passed, refill to max
            if (timeSinceLastRefill >= refillIntervalMs) {
                tokens = maxTokens;
                lastRefillTime = now;
            }
        }

        /**
         * Get remaining tokens
         */
        public synchronized long getTokensRemaining() {
            refillTokens();
            return tokens;
        }

        /**
         * Get seconds until bucket resets
         */
        public synchronized long getSecondsUntilReset() {
            long now = System.currentTimeMillis();
            long timeSinceLastRefill = now - lastRefillTime;
            long msUntilReset = refillIntervalMs - timeSinceLastRefill;
            
            if (msUntilReset < 0) {
                return 0;
            }
            
            return (msUntilReset / 1000) + 1; // Round up
        }
    }
}
