package com.cloud.mpesa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * API Key Validator
 * Validates API keys for POS terminals
 * Supports both token-based and key-based authentication
 */
@Component
public class ApiKeyValidator {

    private static final Logger logger = Logger.getLogger(ApiKeyValidator.class.getName());

    @Value("${api.keys.enabled:true}")
    private boolean apiKeysEnabled;

    // In-memory API key store (can be replaced with database lookup)
    // Format: API_KEY -> {terminalId, tillId, enabled, createdAt, lastUsed}
    private final Map<String, ApiKeyInfo> apiKeyStore = new HashMap<>();

    public ApiKeyValidator() {
        // Initialize with default test keys for development
        initializeDefaultKeys();
    }

    /**
     * Initialize default API keys for testing
     */
    private void initializeDefaultKeys() {
        // DEV/TEST keys - can be overridden in database
        addApiKey("TERM-001-KEY-abc123def456ghi789", "TERM-001", "TILL-001", "Desktop POS Terminal 1");
        addApiKey("TERM-002-KEY-xyz789uvw456mno123", "TERM-002", "TILL-002", "Desktop POS Terminal 2");
    }

    /**
     * Add or update an API key
     */
    public void addApiKey(String apiKey, String terminalId, String tillId, String description) {
        ApiKeyInfo info = new ApiKeyInfo(terminalId, tillId, description);
        apiKeyStore.put(apiKey, info);
        logger.info("API key registered for terminal: " + terminalId + " | Till: " + tillId);
    }

    /**
     * Validate API key
     */
    public boolean validateApiKey(String apiKey) {
        if (!apiKeysEnabled || apiKey == null || apiKey.isEmpty()) {
            return false;
        }

        ApiKeyInfo info = apiKeyStore.get(apiKey);
        if (info != null && info.isEnabled()) {
            info.updateLastUsed();
            logger.info("API key validated for terminal: " + info.getTerminalId());
            return true;
        }

        logger.warning("Invalid API key attempt: " + maskKey(apiKey));
        return false;
    }

    /**
     * Get terminal ID from API key
     */
    public String getTerminalId(String apiKey) {
        ApiKeyInfo info = apiKeyStore.get(apiKey);
        return info != null ? info.getTerminalId() : null;
    }

    /**
     * Get till ID from API key
     */
    public String getTillId(String apiKey) {
        ApiKeyInfo info = apiKeyStore.get(apiKey);
        return info != null ? info.getTillId() : null;
    }

    /**
     * Check if API key is enabled
     */
    public boolean isApiKeyEnabled(String apiKey) {
        ApiKeyInfo info = apiKeyStore.get(apiKey);
        return info != null && info.isEnabled();
    }

    /**
     * Disable API key
     */
    public void disableApiKey(String apiKey) {
        ApiKeyInfo info = apiKeyStore.get(apiKey);
        if (info != null) {
            info.setEnabled(false);
            logger.warning("API key disabled: " + maskKey(apiKey));
        }
    }

    /**
     * Enable API key
     */
    public void enableApiKey(String apiKey) {
        ApiKeyInfo info = apiKeyStore.get(apiKey);
        if (info != null) {
            info.setEnabled(true);
            logger.info("API key enabled: " + maskKey(apiKey));
        }
    }

    /**
     * Mask API key for logging (show only first 8 and last 4 chars)
     */
    private String maskKey(String apiKey) {
        if (apiKey == null || apiKey.length() < 12) {
            return "***";
        }
        return apiKey.substring(0, 8) + "..." + apiKey.substring(apiKey.length() - 4);
    }

    /**
     * API Key Information
     */
    public static class ApiKeyInfo {
        private final String terminalId;
        private final String tillId;
        private final String description;
        private final long createdAt;
        private long lastUsed;
        private boolean enabled;

        public ApiKeyInfo(String terminalId, String tillId, String description) {
            this.terminalId = terminalId;
            this.tillId = tillId;
            this.description = description;
            this.createdAt = System.currentTimeMillis();
            this.lastUsed = System.currentTimeMillis();
            this.enabled = true;
        }

        public String getTerminalId() {
            return terminalId;
        }

        public String getTillId() {
            return tillId;
        }

        public String getDescription() {
            return description;
        }

        public long getCreatedAt() {
            return createdAt;
        }

        public long getLastUsed() {
            return lastUsed;
        }

        public void updateLastUsed() {
            this.lastUsed = System.currentTimeMillis();
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
