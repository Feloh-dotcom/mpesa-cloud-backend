package com.cloud.mpesa.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * HTTP Client Configuration for handling concurrent requests
 * 
 * Uses Spring's built-in SimpleClientHttpRequestFactory for:
 * - Multiple simultaneous POS terminal requests
 * - M-Pesa API callbacks
 * - Payment processing workflows
 */
@Configuration
public class HttpClientConfig {

    /**
     * Configure HTTP client for handling concurrent connections
     */
    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        
        // Connection timeouts
        factory.setConnectTimeout(30000); // 30 seconds
        factory.setReadTimeout(30000);    // 30 seconds
        
        // Use buffering factory to allow logging of request/response bodies
        BufferingClientHttpRequestFactory bufferingFactory = new BufferingClientHttpRequestFactory(factory);
        
        return new RestTemplate(bufferingFactory);
    }
}
