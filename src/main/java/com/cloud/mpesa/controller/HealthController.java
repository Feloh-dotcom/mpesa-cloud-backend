package com.cloud.mpesa.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }

    @GetMapping("/api/health")
    public ResponseEntity<Map<String, Object>> apiHealth() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("status", "UP");
        payload.put("message", "Backend reachable");
        payload.put("timestamp", OffsetDateTime.now().toString());
        return ResponseEntity.ok(payload);
    }
}
