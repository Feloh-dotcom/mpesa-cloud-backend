package com.cloud.mpesa.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS Configuration for POS Network and Production Access
 * 
 * Enables cross-origin requests from:
 * - Private network ranges (192.168.x.x, 10.x.x.x, 172.16.x.x)
 * - Production domain (smarteq.shop)
 * - Local development environments
 */
@Slf4j
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        
        // ============================================================
        // API ENDPOINTS - Accessible from POS network and production
        // ============================================================
                registry
                                .addMapping("/api/**")
                                .allowedOriginPatterns(
                                        // Production domains (exact match)
                                        "https://smarteq.shop",
                                        "https://www.smarteq.shop",

                                        // Local development (any port)
                                        "http://localhost:*",
                                        "http://127.0.0.1:*",

                                        // POS Terminal Network Ranges (Private) - any host/port in range
                                        "http://192.168.*",
                                        "http://10.*",
                                        "http://172.16.*",
                                        "http://172.17.*",
                                        "http://172.18.*",
                                        "http://172.19.*",
                                        "http://172.2*",
                                        "http://172.3*"
                                )
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Authorization", "Content-Type", "X-Total-Count", "X-Request-ID", "X-Response-Time")
                .maxAge(3600)
                .allowCredentials(true);

        // ============================================================
        // WEBSOCKET ENDPOINTS - Real-time dashboard and notifications
        // ============================================================
                registry
                                .addMapping("/ws/**")
                                .allowedOriginPatterns(
                                        "https://smarteq.shop",
                                        "https://www.smarteq.shop",
                                        "http://localhost:*",
                                        "http://127.0.0.1:*",
                                        "http://192.168.*",
                                        "http://10.*",
                                        "http://172.16.*",
                                        "http://172.17.*",
                                        "http://172.18.*",
                                        "http://172.19.*",
                                        "http://172.2*",
                                        "http://172.3*"
                                )
                .allowedMethods("GET", "POST", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600)
                .allowCredentials(true);

        // ============================================================
        // HEALTH CHECK ENDPOINTS - Public access
        // ============================================================
        registry
                .addMapping("/health/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "HEAD", "OPTIONS")
                .maxAge(3600);

        registry
                .addMapping("/actuator/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "HEAD", "OPTIONS")
                .maxAge(3600);

        // ============================================================
        // SAFARICOM CALLBACK ENDPOINT - Must be publicly accessible
        // ============================================================
        registry
                .addMapping("/mpesa/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);

        registry
                .addMapping("/api/mpesa/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Content-Type", "Authorization")
                .maxAge(3600);

        // ============================================================
        // STATIC RESOURCES - Public access with caching
        // ============================================================
        registry
                .addMapping("/static/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "HEAD", "OPTIONS")
                .maxAge(86400);

        // Note: PathPattern in Spring 6 disallows patterns like "/**/*.css".
        // Static assets are already covered by the "/static/**" mapping above.

        log.info("✅ CORS Configuration loaded - POS network accessible");
        log.info("   Allowed origins: Production domain, Local development, Private networks (192.168.x.x, 10.x.x.x, 172.16-31.x.x)");
    }
}
