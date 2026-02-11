package com.cloud.mpesa.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Device Entity - Represents POS terminals/devices that connect to the backend
 * Authoritative source of truth for device registration and status
 * 
 * Serves as the master record for:
 * - Terminal identification and registration
 * - Device connectivity status
 * - Terminal configuration metadata
 * - Audit trail for terminal activities
 */
@Entity
@Table(name = "devices", indexes = {
    @Index(name = "idx_devices_till_id", columnList = "till_id", unique = true),
    @Index(name = "idx_devices_terminal_id", columnList = "terminal_id"),
    @Index(name = "idx_devices_status", columnList = "status"),
    @Index(name = "idx_devices_created_at", columnList = "created_at DESC")
})
@Access(AccessType.FIELD)
public class DeviceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /**
     * Till number - Unique identifier for the POS till (from uniCenta)
     * Used as primary key reference across all transactions
     */
    @Column(name = "till_id", unique = true, nullable = false, length = 50)
    private String tillId;

    /**
     * Terminal/Register ID - Physical terminal identifier
     */
    @Column(name = "terminal_id", nullable = false, length = 50)
    private String terminalId;

    /**
     * Device name/label for identification
     */
    @Column(name = "device_name", length = 255)
    private String deviceName;

    /**
     * Device location/branch
     */
    @Column(name = "location", length = 255)
    private String location;

    /**
     * Device status: ACTIVE, INACTIVE, MAINTENANCE, DECOMMISSIONED
     */
    @Column(name = "status", length = 50, nullable = false)
    private String status; // ACTIVE, INACTIVE, MAINTENANCE, DECOMMISSIONED

    /**
     * Last known IP address of the device
     */
    @Column(name = "last_ip_address", length = 45)
    private String lastIpAddress;

    /**
     * Current connection status with backend
     */
    @Column(name = "is_connected", nullable = false)
    private Boolean isConnected = false;

    /**
     * Last WebSocket connection timestamp
     */
    @Column(name = "last_connected_at")
    private LocalDateTime lastConnectedAt;

    /**
     * Device firmware/software version
     */
    @Column(name = "device_version", length = 100)
    private String deviceVersion;

    /**
     * Configuration JSON - Device-specific settings
     */
    @Column(name = "config_json", columnDefinition = "JSON")
    private String configJson;

    /**
     * Notes/comments about the device
     */
    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    /**
     * Total transactions processed by this device
     */
    @Column(name = "total_transactions", nullable = false)
    private Long totalTransactions = 0L;

    /**
     * Total sales amount processed
     */
    @Column(name = "total_sales_amount", nullable = false)
    private java.math.BigDecimal totalSalesAmount = java.math.BigDecimal.ZERO;

    /**
     * Device registration timestamp
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Last update timestamp
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = "ACTIVE";
        }
        if (isConnected == null) {
            isConnected = false;
        }
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Constructors
    public DeviceEntity() {}

    public DeviceEntity(String tillId, String terminalId, String deviceName) {
        this.tillId = tillId;
        this.terminalId = terminalId;
        this.deviceName = deviceName;
        this.status = "ACTIVE";
        this.isConnected = false;
        this.totalTransactions = 0L;
        this.totalSalesAmount = java.math.BigDecimal.ZERO;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTillId() {
        return tillId;
    }

    public void setTillId(String tillId) {
        this.tillId = tillId;
    }

    public String getTerminalId() {
        return terminalId;
    }

    public void setTerminalId(String terminalId) {
        this.terminalId = terminalId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getLastIpAddress() {
        return lastIpAddress;
    }

    public void setLastIpAddress(String lastIpAddress) {
        this.lastIpAddress = lastIpAddress;
    }

    public Boolean getIsConnected() {
        return isConnected;
    }

    public void setIsConnected(Boolean connected) {
        isConnected = connected;
    }

    public LocalDateTime getLastConnectedAt() {
        return lastConnectedAt;
    }

    public void setLastConnectedAt(LocalDateTime lastConnectedAt) {
        this.lastConnectedAt = lastConnectedAt;
    }

    public String getDeviceVersion() {
        return deviceVersion;
    }

    public void setDeviceVersion(String deviceVersion) {
        this.deviceVersion = deviceVersion;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Long getTotalTransactions() {
        return totalTransactions;
    }

    public void setTotalTransactions(Long totalTransactions) {
        this.totalTransactions = totalTransactions;
    }

    public java.math.BigDecimal getTotalSalesAmount() {
        return totalSalesAmount;
    }

    public void setTotalSalesAmount(java.math.BigDecimal totalSalesAmount) {
        this.totalSalesAmount = totalSalesAmount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "DeviceEntity{" +
                "id=" + id +
                ", tillId='" + tillId + '\'' +
                ", terminalId='" + terminalId + '\'' +
                ", deviceName='" + deviceName + '\'' +
                ", status='" + status + '\'' +
                ", isConnected=" + isConnected +
                ", totalTransactions=" + totalTransactions +
                ", createdAt=" + createdAt +
                '}';
    }
}
