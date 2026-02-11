package com.cloud.mpesa.config;

import com.cloud.mpesa.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.logging.Logger;

/**
 * JWT Authentication Filter
 * Extracts and validates JWT tokens from Authorization header
 * Also supports API key authentication for POS terminals
 * 
 * AUTHENTICATION METHODS:
 * 1. JWT Token: Authorization: Bearer <jwt_token>
 * 2. API Key: X-API-Key: <api_key>
 * 3. Combined: Both JWT and API Key can be used together
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = Logger.getLogger(JwtAuthenticationFilter.class.getName());
    private final AuthService authService;
    private final ApiKeyValidator apiKeyValidator;

    public JwtAuthenticationFilter(AuthService authService, ApiKeyValidator apiKeyValidator) {
        this.authService = authService;
        this.apiKeyValidator = apiKeyValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        try {
            // Try JWT token first
            String token = extractTokenFromRequest(request);
            if (token != null && authService.validateToken(token)) {
                String username = authService.getUsernameFromToken(token);
                String role = authService.getRoleFromToken(token);

                // Create authentication token with JWT
                UsernamePasswordAuthenticationToken authentication = 
                    new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role))
                    );

                SecurityContextHolder.getContext().setAuthentication(authentication);
                logger.info("JWT token validated for user: " + username);
                filterChain.doFilter(request, response);
                return;
            }

            // Try API Key authentication if JWT fails
            String apiKey = extractApiKeyFromRequest(request);
            if (apiKey != null && apiKeyValidator.validateApiKey(apiKey)) {
                String terminalId = apiKeyValidator.getTerminalId(apiKey);
                
                // Create authentication token with API Key
                // Grant POS role for API key authentication
                UsernamePasswordAuthenticationToken authentication = 
                    new UsernamePasswordAuthenticationToken(
                        terminalId,
                        null,
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_POS"))
                    );

                SecurityContextHolder.getContext().setAuthentication(authentication);
                logger.info("API key validated for terminal: " + terminalId);
                filterChain.doFilter(request, response);
                return;
            }

            // No valid authentication found
            logger.warning("No valid authentication found for request to: " + request.getRequestURI());

        } catch (Exception e) {
            logger.warning("Authentication validation failed: " + e.getMessage());
        }

        // Continue filter chain (security config will reject if auth required)
        filterChain.doFilter(request, response);
    }

    /**
     * Extract JWT token from Authorization header
     * Expected format: Bearer <token>
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    /**
     * Extract API Key from X-API-Key header
     * Expected format: X-API-Key: <api_key>
     */
    private String extractApiKeyFromRequest(HttpServletRequest request) {
        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isEmpty()) {
            return apiKey;
        }
        return null;
    }
}
