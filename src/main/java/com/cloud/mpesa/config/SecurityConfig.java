package com.cloud.mpesa.config;

import com.cloud.mpesa.service.AuthService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final AuthService authService;
    private final ApiKeyValidator apiKeyValidator;
    private final AccessLoggingFilter accessLoggingFilter;
    private final RateLimitingFilter rateLimitingFilter;
    private final PosTokenFilter posTokenFilter;

    public SecurityConfig(AuthService authService, ApiKeyValidator apiKeyValidator,
                         AccessLoggingFilter accessLoggingFilter, RateLimitingFilter rateLimitingFilter,
                         PosTokenFilter posTokenFilter) {
        this.authService = authService;
        this.apiKeyValidator = apiKeyValidator;
        this.accessLoggingFilter = accessLoggingFilter;
        this.rateLimitingFilter = rateLimitingFilter;
        this.posTokenFilter = posTokenFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> {
                // CORS is configured in CorsConfig.java via WebMvcConfigurer
                // This enables Spring Security to work with CORS settings
            })
            .sessionManagement(sm ->
                sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                // ================== CORS PREFLIGHT REQUESTS ==================
                // All OPTIONS requests (CORS preflight) must be allowed without auth
                .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                
                // ================== PUBLIC ENDPOINTS ==================
                // Static resources (CSS, JS, images, fonts) - no auth needed
                .requestMatchers("/dashboard.css").permitAll()
                .requestMatchers("/dashboard.js").permitAll()
                .requestMatchers("/images/**").permitAll()
                .requestMatchers("/favicon.ico").permitAll()
                .requestMatchers("/*.css").permitAll()
                .requestMatchers("/*.js").permitAll()
                .requestMatchers("/static/**").permitAll()
                .requestMatchers("/assets/**").permitAll()
                
                // Health/actuator endpoints
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/health").permitAll()
                .requestMatchers("/api/health/**").permitAll()
                
                // ================== AUTH ENDPOINTS ==================
                // Auth endpoints (public - no auth needed to login)
                .requestMatchers("/api/auth/login").permitAll()
                .requestMatchers("/api/auth/register").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                
                // ================== SAFARICOM WEBHOOK ENDPOINTS ==================
                // Safaricom callback endpoints - MUST be public and accessible from internet
                // These endpoints are secured by Safaricom's IP whitelist and signature verification
                .requestMatchers("/api/mpesa/**").permitAll()
                .requestMatchers("/mpesa/**").permitAll()
                
                // ================== WEBSOCKET ENDPOINTS ==================
                // WebSocket endpoints (public for initial connection)
                // Real security is in the WebSocket handler
                .requestMatchers("/ws/**").permitAll()
                .requestMatchers("/ws/dashboard").permitAll()
                
                // ================== DASHBOARD PAGES ==================
                // Dashboard pages (public, JWT validated in WebSocket)
                .requestMatchers("/dashboard", "/dashboard.html").permitAll()
                .requestMatchers("/dashboard/**").permitAll()
                
                // ================== POS ENDPOINTS ==================
                // POS Sales submission endpoints - allow without auth (validated by backend)
                .requestMatchers("/api/sales/receive", "/api/sales/submit").permitAll()
                
                // ================== DEVICE ENDPOINTS ==================
                // Device management endpoints - requires authentication
                .requestMatchers("/api/devices/**").authenticated()
                
                // ================== DASHBOARD API ENDPOINTS ==================
                // Dashboard APIs - requires JWT authentication
                .requestMatchers("/api/dashboard/**").authenticated()
                // Other sales APIs (reporting etc.) require auth
                .requestMatchers("/api/sales/internal/**").authenticated()
                .requestMatchers("/api/payments/**").authenticated()
                
                // ================== DEFAULT SECURITY ==================
                // Everything else requires authentication
                .anyRequest().authenticated()
            )
            // Add custom filters in order
            // 1. Access logging - logs all requests
            .addFilterBefore(accessLoggingFilter, UsernamePasswordAuthenticationFilter.class)
            // 2. Rate limiting - rate limits POS requests
            .addFilterBefore(rateLimitingFilter, UsernamePasswordAuthenticationFilter.class)
            // 3. POS token validation (shared secret for POS endpoints)
            .addFilterBefore(posTokenFilter, UsernamePasswordAuthenticationFilter.class)
            // 4. JWT/API Key authentication
            .addFilterBefore(new JwtAuthenticationFilter(authService, apiKeyValidator), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
