package com.cloud.mpesa.controller;

import com.cloud.mpesa.dto.JwtTokenResponse;
import com.cloud.mpesa.dto.LoginRequest;
import com.cloud.mpesa.dto.PasswordResetRequest;
import com.cloud.mpesa.dto.PasswordResetConfirm;
import com.cloud.mpesa.entity.UserEntity;
import com.cloud.mpesa.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.logging.Logger;

/**
 * Authentication Controller
 * Handles user login and JWT token generation
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger logger = Logger.getLogger(AuthController.class.getName());
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Login endpoint
     * POST /api/auth/login
     * Request body: { "username": "user", "password": "pass" }
     * Response: { "token": "jwt_token", "tokenType": "Bearer", "username": "user", "role": "ADMIN", "expiresIn": 86400000 }
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        try {
            if (loginRequest.getUsername() == null || loginRequest.getUsername().isEmpty()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Username is required"));
            }

            if (loginRequest.getPassword() == null || loginRequest.getPassword().isEmpty()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Password is required"));
            }

            JwtTokenResponse response = authService.login(loginRequest);
            logger.info("User login successful: " + loginRequest.getUsername());
            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            logger.warning("Login failed: " + e.getMessage());
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            logger.severe("Unexpected error during login: " + e.getMessage());
            return ResponseEntity.status(500).body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Register endpoint (admin only in production)
     * POST /api/auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestParam String username,
                                     @RequestParam String password,
                                     @RequestParam String fullName,
                                     @RequestParam String email,
                                     @RequestParam String role) {
        try {
            UserEntity user = authService.registerUser(username, password, fullName, email, role);
            logger.info("User registered successfully: " + username);
            return ResponseEntity.ok(new SuccessResponse("User registered successfully", user.getUsername()));

        } catch (RuntimeException e) {
            logger.warning("Registration failed: " + e.getMessage());
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            logger.severe("Unexpected error during registration: " + e.getMessage());
            return ResponseEntity.status(500).body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Validate token endpoint
     * GET /api/auth/validate
     */
    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Missing or invalid Authorization header"));
            }

            String token = authHeader.substring(7);
            boolean isValid = authService.validateToken(token);

            if (isValid) {
                String username = authService.getUsernameFromToken(token);
                String role = authService.getRoleFromToken(token);
                return ResponseEntity.ok(new TokenValidationResponse(true, username, role));
            } else {
                return ResponseEntity.status(401).body(new TokenValidationResponse(false, null, null));
            }

        } catch (Exception e) {
            logger.warning("Token validation error: " + e.getMessage());
            return ResponseEntity.status(401).body(new ErrorResponse("Invalid token"));
        }
    }

    /**
     * Request password reset endpoint
     * POST /api/auth/request-password-reset
     */
    @PostMapping("/request-password-reset")
    public ResponseEntity<?> requestPasswordReset(@RequestBody PasswordResetRequest request) {
        try {
            if (request.getUsername() == null || request.getUsername().isEmpty()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Username is required"));
            }

            String message = authService.requestPasswordReset(request.getUsername());
            logger.info("Password reset requested for user: " + request.getUsername());

            return ResponseEntity.ok(new SuccessResponse(message, null));

        } catch (RuntimeException e) {
            logger.warning("Password reset request failed: " + e.getMessage());
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            logger.severe("Unexpected error during password reset request: " + e.getMessage());
            return ResponseEntity.status(500).body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Confirm password reset endpoint
     * POST /api/auth/reset-password
     */
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody PasswordResetConfirm request) {
        try {
            if (request.getResetCode() == null || request.getResetCode().isEmpty()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Reset code is required"));
            }

            if (request.getNewPassword() == null || request.getNewPassword().isEmpty()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("New password is required"));
            }

            authService.confirmPasswordReset(request.getResetCode(), request.getNewPassword());
            logger.info("Password reset successful");

            return ResponseEntity.ok(new SuccessResponse("Password reset successful! You can now login with your new password.", null));

        } catch (RuntimeException e) {
            logger.warning("Password reset failed: " + e.getMessage());
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            logger.severe("Unexpected error during password reset: " + e.getMessage());
            return ResponseEntity.status(500).body(new ErrorResponse("Internal server error"));
        }
    }

    // Inner classes for responses
    public static class ErrorResponse {
        private String error;
        private String message;

        public ErrorResponse(String message) {
            this.error = "ERROR";
            this.message = message;
        }

        public String getError() {
            return error;
        }

        public String getMessage() {
            return message;
        }
    }

    public static class SuccessResponse {
        private String status;
        private String message;
        private Object data;

        public SuccessResponse(String message, Object data) {
            this.status = "SUCCESS";
            this.message = message;
            this.data = data;
        }

        public String getStatus() {
            return status;
        }

        public String getMessage() {
            return message;
        }

        public Object getData() {
            return data;
        }
    }

    public static class TokenValidationResponse {
        private boolean valid;
        private String username;
        private String role;

        public TokenValidationResponse(boolean valid, String username, String role) {
            this.valid = valid;
            this.username = username;
            this.role = role;
        }

        public boolean isValid() {
            return valid;
        }

        public String getUsername() {
            return username;
        }

        public String getRole() {
            return role;
        }
    }
}
