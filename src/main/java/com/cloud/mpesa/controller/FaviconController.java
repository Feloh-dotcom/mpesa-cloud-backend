package com.cloud.mpesa.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Favicon Controller
 * Handles favicon.ico requests to prevent 404/500 errors
 */
@RestController
@RequestMapping("/favicon.ico")
public class FaviconController {

    /**
     * Handle favicon.ico requests
     * Returns 204 No Content to prevent 404 errors
     */
    @GetMapping
    public ResponseEntity<Void> favicon() {
        return ResponseEntity.noContent().build();
    }
}
