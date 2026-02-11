package com.cloud.mpesa.controller;

import com.cloud.mpesa.dto.DeviceRequest;
import com.cloud.mpesa.dto.DeviceResponse;
import com.cloud.mpesa.entity.DeviceEntity;
import com.cloud.mpesa.service.DeviceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.logging.Logger;

/**
 * Device Controller
 * REST endpoints for device management and monitoring
 * 
 * BACKEND AUTHORITY:
 * All device registrations and status changes are authoritative in Backend
 * Dashboard reads device status exclusively from Backend via these endpoints
 */
@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private static final Logger logger = Logger.getLogger(DeviceController.class.getName());
    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    /**
     * Register a new device/terminal
     * POST /api/devices/register
     */
    @PostMapping("/register")
    public ResponseEntity<?> registerDevice(@Valid @RequestBody DeviceRequest request) {
        try {
            DeviceEntity device = deviceService.registerDevice(
                request.getTillId(),
                request.getTerminalId(),
                request.getDeviceName(),
                request.getLocation()
            );
            
            logger.info("Device registered successfully: " + device.getTillId());
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(entityToResponse(device));
        } catch (Exception e) {
            logger.severe("Error registering device: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("REGISTRATION_ERROR", e.getMessage()));
        }
    }

    /**
     * Get all devices
     * GET /api/devices
     */
    @GetMapping
    public ResponseEntity<?> getAllDevices() {
        try {
            List<DeviceResponse> devices = deviceService.getAllDevices().stream()
                    .map(this::entityToResponse)
                    .collect(Collectors.toList());
            
            return ResponseEntity.ok(devices);
        } catch (Exception e) {
            logger.severe("Error fetching devices: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("FETCH_ERROR", e.getMessage()));
        }
    }

    /**
     * Get device by till ID
     * GET /api/devices/{tillId}
     */
    @GetMapping("/{tillId}")
    public ResponseEntity<?> getDevice(@PathVariable String tillId) {
        try {
            Optional<DeviceEntity> device = deviceService.getDeviceByTillId(tillId);
            
            if (device.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ErrorResponse("NOT_FOUND", "Device not found: " + tillId));
            }
            
            return ResponseEntity.ok(entityToResponse(device.get()));
        } catch (Exception e) {
            logger.severe("Error fetching device: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("FETCH_ERROR", e.getMessage()));
        }
    }

    /**
     * Get all active devices
     * GET /api/devices/status/active
     */
    @GetMapping("/status/active")
    public ResponseEntity<?> getActiveDevices() {
        try {
            List<DeviceResponse> devices = deviceService.getActiveDevices().stream()
                    .map(this::entityToResponse)
                    .collect(Collectors.toList());
            
            return ResponseEntity.ok(devices);
        } catch (Exception e) {
            logger.severe("Error fetching active devices: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("FETCH_ERROR", e.getMessage()));
        }
    }

    /**
     * Get all connected devices
     * GET /api/devices/status/connected
     */
    @GetMapping("/status/connected")
    public ResponseEntity<?> getConnectedDevices() {
        try {
            List<DeviceResponse> devices = deviceService.getConnectedDevices().stream()
                    .map(this::entityToResponse)
                    .collect(Collectors.toList());
            
            return ResponseEntity.ok(devices);
        } catch (Exception e) {
            logger.severe("Error fetching connected devices: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("FETCH_ERROR", e.getMessage()));
        }
    }

    /**
     * Update device status
     * PATCH /api/devices/{tillId}/status
     */
    @PatchMapping("/{tillId}/status")
    public ResponseEntity<?> updateDeviceStatus(
            @PathVariable String tillId,
            @RequestParam String status) {
        try {
            deviceService.updateDeviceStatus(tillId, status);
            
            Optional<DeviceEntity> device = deviceService.getDeviceByTillId(tillId);
            logger.info("Device status updated: " + tillId + " -> " + status);
            
            return ResponseEntity.ok(entityToResponse(device.get()));
        } catch (Exception e) {
            logger.severe("Error updating device status: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("UPDATE_ERROR", e.getMessage()));
        }
    }

    /**
     * Update device connection status
     * PATCH /api/devices/{tillId}/connection
     */
    @PatchMapping("/{tillId}/connection")
    public ResponseEntity<?> updateDeviceConnection(
            @PathVariable String tillId,
            @RequestParam Boolean isConnected,
            @RequestParam(required = false) String ipAddress) {
        try {
            deviceService.updateDeviceConnection(tillId, isConnected, ipAddress);
            
            Optional<DeviceEntity> device = deviceService.getDeviceByTillId(tillId);
            logger.info("Device connection updated: " + tillId + " -> " + (isConnected ? "CONNECTED" : "DISCONNECTED"));
            
            return ResponseEntity.ok(entityToResponse(device.get()));
        } catch (Exception e) {
            logger.severe("Error updating device connection: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("UPDATE_ERROR", e.getMessage()));
        }
    }

    /**
     * Update device version
     * PATCH /api/devices/{tillId}/version
     */
    @PatchMapping("/{tillId}/version")
    public ResponseEntity<?> updateDeviceVersion(
            @PathVariable String tillId,
            @RequestParam String version) {
        try {
            deviceService.updateDeviceVersion(tillId, version);
            
            Optional<DeviceEntity> device = deviceService.getDeviceByTillId(tillId);
            logger.info("Device version updated: " + tillId + " -> " + version);
            
            return ResponseEntity.ok(entityToResponse(device.get()));
        } catch (Exception e) {
            logger.severe("Error updating device version: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("UPDATE_ERROR", e.getMessage()));
        }
    }

    /**
     * Get device health summary
     * BACKEND AUTHORITY: Authoritative device analytics
     * GET /api/devices/health/summary
     */
    @GetMapping("/health/summary")
    public ResponseEntity<?> getDeviceHealthSummary() {
        try {
            DeviceService.DeviceHealthSummary summary = deviceService.getDeviceHealthSummary();
            return ResponseEntity.ok(summary);
        } catch (Exception e) {
            logger.severe("Error fetching device health summary: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("FETCH_ERROR", e.getMessage()));
        }
    }

    /**
     * Get devices by location
     * GET /api/devices/location/{location}
     */
    @GetMapping("/location/{location}")
    public ResponseEntity<?> getDevicesByLocation(@PathVariable String location) {
        try {
            List<DeviceResponse> devices = deviceService.getDevicesByLocation(location).stream()
                    .map(this::entityToResponse)
                    .collect(Collectors.toList());
            
            return ResponseEntity.ok(devices);
        } catch (Exception e) {
            logger.severe("Error fetching devices by location: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("FETCH_ERROR", e.getMessage()));
        }
    }

    /**
     * Convert entity to response DTO
     */
    private DeviceResponse entityToResponse(DeviceEntity device) {
        DeviceResponse response = new DeviceResponse();
        response.setId(device.getId());
        response.setTillId(device.getTillId());
        response.setTerminalId(device.getTerminalId());
        response.setDeviceName(device.getDeviceName());
        response.setLocation(device.getLocation());
        response.setStatus(device.getStatus());
        response.setLastIpAddress(device.getLastIpAddress());
        response.setIsConnected(device.getIsConnected());
        response.setLastConnectedAt(device.getLastConnectedAt());
        response.setDeviceVersion(device.getDeviceVersion());
        response.setTotalTransactions(device.getTotalTransactions());
        response.setTotalSalesAmount(device.getTotalSalesAmount());
        response.setCreatedAt(device.getCreatedAt());
        response.setUpdatedAt(device.getUpdatedAt());
        return response;
    }

    /**
     * Error response class
     */
    public static class ErrorResponse {
        private String status;
        private String message;

        public ErrorResponse(String status, String message) {
            this.status = status;
            this.message = message;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
