package com.cloud.mpesa.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.logging.Logger;

/**
 * POS Token Filter
 *
 * Enforces a shared POS token for UniCenta / POS requests.
 *
 * Header (default):
 *   X-POS-TOKEN: <shared-secret>
 *
 * Applies ONLY to:
 *   - /api/sales/** (HTTP POS submission)
 *
 * NOTE:
 *   We intentionally DO NOT enforce the token on /ws/payments
 *   because many POS/WebSocket clients (like UniCenta) cannot
 *   send custom headers during the WebSocket handshake.
 */
@Component
public class PosTokenFilter extends OncePerRequestFilter {

    private static final Logger logger = Logger.getLogger(PosTokenFilter.class.getName());

    /**
     * HTTP header name used by POS to send its token.
     */
    @Value("${pos.token.header:X-POS-TOKEN}")
    private String posTokenHeader;

    /**
     * When true AND a non-blank pos.token.value is configured,
     * POS token becomes mandatory for /api/sales/** requests.
     * Default: false (logging only, non-breaking for existing POS setups).
     */
    @Value("${pos.token.required:false}")
    private boolean posTokenRequired;

    /**
     * Shared secret token value. If blank or missing, the filter will
     * NOT block requests even when pos.token.required=true; it will
     * only log, to avoid misconfiguration taking POS fully offline.
     */
    @Value("${pos.token.value:}")
    private String configuredToken;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String requestUri = request.getRequestURI();

        // Apply only to HTTP POS endpoints (not WebSocket handshakes)
        boolean isPosRequest = requestUri.startsWith("/api/sales");

        if (!isPosRequest) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = request.getHeader(posTokenHeader);

        // Expose token for downstream usage if needed
        if (token != null && !token.isBlank()) {
            request.setAttribute("POS_TOKEN", token);
        }

        // If token enforcement is not fully configured, log only and do not block
        if (!posTokenRequired || configuredToken == null || configuredToken.isBlank()) {
            if (token != null && !token.isBlank()) {
                logger.info("✓ POS token present for request: " + requestUri + " (enforcement disabled)");
            } else {
                logger.fine("POS token not present for request: " + requestUri + " (enforcement disabled)");
            }
            filterChain.doFilter(request, response);
            return;
        }

        // Enforce token presence
        if (token == null || token.isBlank()) {
            logger.warning("✗ REJECTED: Missing POS token for request: " + requestUri);
            logger.info("Expected header: " + posTokenHeader);
            reject(response, "Missing POS token");
            return;
        }

        // Enforce token value
        if (!configuredToken.equals(token)) {
            logger.warning("✗ REJECTED: Invalid POS token for request: " + requestUri);
            logger.info("Token length received: " + token.length() + ", expected length: " + configuredToken.length());
            logger.fine("First 10 chars of token: " + (token.length() > 10 ? token.substring(0, 10) : token));
            reject(response, "Invalid POS token");
            return;
        }

        logger.info("✓ POS token ACCEPTED for request: " + requestUri);
        filterChain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write(
                "{\"status\":\"ERROR\",\"message\":\"" + message + "\",\"timestamp\":" +
                        System.currentTimeMillis() + "}"
        );
    }
}
