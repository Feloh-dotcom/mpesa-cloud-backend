package com.cloud.mpesa.service;

import com.cloud.mpesa.entity.DeviceEntity;
import com.cloud.mpesa.repository.DeviceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Device Service
 * Handles device registration, status management, and device-level analytics
 * 
 * BACKEND AS AUTHORITATIVE SOURCE:
 * - All device registrations validated and persisted in Backend
 * - Device status is single source of truth for connectivity and availability
 * - Device metrics (transactions, sales) aggregated and reported from Backend only
 */
@Service
public class DeviceService {

    private static final Logger logger = Logger.getLogger(DeviceService.class.getName());
    private static final String VALID_STATUS = "ACTIVE|INACTIVE|MAINTENANCE|DECOMMISSIONED";

    private final DeviceRepository deviceRepository;

    public DeviceService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    /**
     * Register a new device/terminal
     * BACKEND VALIDATION: Ensures device is authoritative and properly registered
     */
    @Transactional
    public DeviceEntity registerDevice(String tillId, String terminalId, String deviceName, String location) {
        // Validate inputs
        validateDeviceRegistration(tillId, terminalId);

        // Check if device already registered
        if (deviceRepository.findByTillId(tillId).isPresent()) {
            throw new RuntimeException("Device with till ID '" + tillId + "' is already registered");
        }

        // Create new device entity
        DeviceEntity device = new DeviceEntity(tillId, terminalId, deviceName);
        device.setLocation(location);
        device.setStatus("ACTIVE");
        device.setIsConnected(false);
        device.setTotalTransactions(0L);
        device.setTotalSalesAmount(BigDecimal.ZERO);

        DeviceEntity savedDevice = deviceRepository.save(device);
        logger.info("Device registered successfully: till=" + tillId + ", terminal=" + terminalId);

        return savedDevice;
    }

    /**
     * Update device connectivity status
     * Called when device connects/disconnects via WebSocket
     */
    @Transactional
    public void updateDeviceConnection(String tillId, Boolean isConnected, String ipAddress) {
        Optional<DeviceEntity> deviceOpt = deviceRepository.findByTillId(tillId);
        
        if (deviceOpt.isEmpty()) {
            throw new RuntimeException("Device not found: " + tillId);
        }

        DeviceEntity device = deviceOpt.get();
        device.setIsConnected(isConnected);
        device.setLastIpAddress(ipAddress);
        
        if (isConnected) {
            device.setLastConnectedAt(LocalDateTime.now());
            logger.info("Device connected: till=" + tillId + ", ip=" + ipAddress);
        } else {
            logger.info("Device disconnected: till=" + tillId);
        }

        deviceRepository.save(device);
    }

    /**
     * Update device status
     * Supports: ACTIVE, INACTIVE, MAINTENANCE, DECOMMISSIONED
     */
    @Transactional
    public void updateDeviceStatus(String tillId, String newStatus) {
        // Validate status
        if (!isValidStatus(newStatus)) {
            throw new RuntimeException("Invalid device status: " + newStatus + 
                    ". Valid values: ACTIVE, INACTIVE, MAINTENANCE, DECOMMISSIONED");
        }

        Optional<DeviceEntity> deviceOpt = deviceRepository.findByTillId(tillId);
        
        if (deviceOpt.isEmpty()) {
            throw new RuntimeException("Device not found: " + tillId);
        }

        DeviceEntity device = deviceOpt.get();
        String oldStatus = device.getStatus();
        device.setStatus(newStatus);
        deviceRepository.save(device);

        logger.info("Device status updated: till=" + tillId + ", from=" + oldStatus + ", to=" + newStatus);
    }

    /**
     * Update device firmware/software version
     */
    @Transactional
    public void updateDeviceVersion(String tillId, String version) {
        Optional<DeviceEntity> deviceOpt = deviceRepository.findByTillId(tillId);
        
        if (deviceOpt.isEmpty()) {
            throw new RuntimeException("Device not found: " + tillId);
        }

        DeviceEntity device = deviceOpt.get();
        device.setDeviceVersion(version);
        deviceRepository.save(device);

        logger.info("Device version updated: till=" + tillId + ", version=" + version);
    }

    /**
     * Increment transaction counter for device
     * Called when sale is recorded for this device
     *
     * Uses REQUIRES_NEW so that failures here do NOT
     * roll back the main sale transaction. Sales should
     * still be persisted even if device metrics update fails.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void incrementTransactionCount(String tillId, BigDecimal saleAmount) {
        Optional<DeviceEntity> deviceOpt = deviceRepository.findByTillId(tillId);
        
        if (deviceOpt.isEmpty()) {
            throw new RuntimeException("Device not found: " + tillId);
        }

        DeviceEntity device = deviceOpt.get();
        device.setTotalTransactions(device.getTotalTransactions() + 1);
        device.setTotalSalesAmount(device.getTotalSalesAmount().add(saleAmount));
        deviceRepository.save(device);
    }

    /**
     * Get device by till ID
     */
    public Optional<DeviceEntity> getDeviceByTillId(String tillId) {
        return deviceRepository.findByTillId(tillId);
    }

    /**
     * Get device by terminal ID
     */
    public Optional<DeviceEntity> getDeviceByTerminalId(String terminalId) {
        return deviceRepository.findByTerminalId(terminalId);
    }

    /**
     * Get all devices
     */
    public List<DeviceEntity> getAllDevices() {
        return deviceRepository.findAll();
    }

    /**
     * Get all active devices
     */
    public List<DeviceEntity> getActiveDevices() {
        return deviceRepository.findByStatus("ACTIVE");
    }

    /**
     * Get all connected devices
     */
    public List<DeviceEntity> getConnectedDevices() {
        return deviceRepository.findByIsConnected(true);
    }

    /**
     * Get all active and currently connected devices
     */
    public List<DeviceEntity> getActiveAndConnectedDevices() {
        return deviceRepository.findByStatusAndIsConnected("ACTIVE", true);
    }

    /**
     * Get devices by location
     */
    public List<DeviceEntity> getDevicesByLocation(String location) {
        return deviceRepository.findByLocation(location);
    }

    /**
     * Get device count by status
     */
    public long getDeviceCountByStatus(String status) {
        return deviceRepository.countByStatus(status);
    }

    /**
     * Get total transactions across all devices
     * BACKEND AUTHORITY: Authoritative aggregation for reporting
     */
    public Long getTotalTransactionsAcrossAllDevices() {
        return deviceRepository.getTotalTransactionsAcrossAllDevices();
    }

    /**
     * Get total sales amount across all devices
     * BACKEND AUTHORITY: Authoritative aggregation for reporting
     */
    public BigDecimal getTotalSalesAcrossAllDevices() {
        return deviceRepository.getTotalSalesAcrossAllDevices();
    }

    /**
     * Get device health/status summary
     * Used for monitoring dashboard
     */
    public DeviceHealthSummary getDeviceHealthSummary() {
        List<DeviceEntity> allDevices = deviceRepository.findAll();
        
        DeviceHealthSummary summary = new DeviceHealthSummary();
        summary.setTotalDevices((long) allDevices.size());
        summary.setActiveDevices(deviceRepository.countByStatus("ACTIVE"));
        summary.setConnectedDevices(allDevices.stream().filter(d -> d.getIsConnected()).count());
        summary.setInactiveDevices(deviceRepository.countByStatus("INACTIVE"));
        summary.setMaintenanceDevices(deviceRepository.countByStatus("MAINTENANCE"));
        summary.setDecommissionedDevices(deviceRepository.countByStatus("DECOMMISSIONED"));
        summary.setTotalTransactions(getTotalTransactionsAcrossAllDevices());
        summary.setTotalSalesAmount(getTotalSalesAcrossAllDevices());
        
        return summary;
    }

    /**
     * Validate device registration inputs
     */
    private void validateDeviceRegistration(String tillId, String terminalId) {
        if (tillId == null || tillId.trim().isEmpty()) {
            throw new RuntimeException("Till ID is required");
        }
        if (tillId.length() > 50) {
            throw new RuntimeException("Till ID must not exceed 50 characters");
        }

        if (terminalId == null || terminalId.trim().isEmpty()) {
            throw new RuntimeException("Terminal ID is required");
        }
        if (terminalId.length() > 50) {
            throw new RuntimeException("Terminal ID must not exceed 50 characters");
        }
    }

    /**
     * Validate device status value
     */
    private boolean isValidStatus(String status) {
        if (status == null) return false;
        return status.equals("ACTIVE") || 
               status.equals("INACTIVE") || 
               status.equals("MAINTENANCE") || 
               status.equals("DECOMMISSIONED");
    }

    /**
     * Helper class for device health summary
     */
    public static class DeviceHealthSummary {
        private Long totalDevices;
        private Long activeDevices;
        private Long connectedDevices;
        private Long inactiveDevices;
        private Long maintenanceDevices;
        private Long decommissionedDevices;
        private Long totalTransactions;
        private BigDecimal totalSalesAmount;

        // Getters and Setters
        public Long getTotalDevices() { return totalDevices; }
        public void setTotalDevices(Long totalDevices) { this.totalDevices = totalDevices; }

        public Long getActiveDevices() { return activeDevices; }
        public void setActiveDevices(Long activeDevices) { this.activeDevices = activeDevices; }

        public Long getConnectedDevices() { return connectedDevices; }
        public void setConnectedDevices(Long connectedDevices) { this.connectedDevices = connectedDevices; }

        public Long getInactiveDevices() { return inactiveDevices; }
        public void setInactiveDevices(Long inactiveDevices) { this.inactiveDevices = inactiveDevices; }

        public Long getMaintenanceDevices() { return maintenanceDevices; }
        public void setMaintenanceDevices(Long maintenanceDevices) { this.maintenanceDevices = maintenanceDevices; }

        public Long getDecommissionedDevices() { return decommissionedDevices; }
        public void setDecommissionedDevices(Long decommissionedDevices) { this.decommissionedDevices = decommissionedDevices; }

        public Long getTotalTransactions() { return totalTransactions; }
        public void setTotalTransactions(Long totalTransactions) { this.totalTransactions = totalTransactions; }

        public BigDecimal getTotalSalesAmount() { return totalSalesAmount; }
        public void setTotalSalesAmount(BigDecimal totalSalesAmount) { this.totalSalesAmount = totalSalesAmount; }
    }
}
