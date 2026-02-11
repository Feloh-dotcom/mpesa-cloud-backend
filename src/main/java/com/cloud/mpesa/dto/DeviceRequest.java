package com.cloud.mpesa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

/**
 * Device Request DTO - For registering and managing devices
 * 
 * JSON Structure Expected:
 * {
 *   "tillId": "TILL-001",
 *   "terminalId": "TERM-001",
 *   "deviceName": "POS Terminal 1",
 *   "location": "Sales Counter",
 *   "deviceVersion": "1.0.0"
 * }
 * 
 * Validation Rules:
 * - tillId: Required, 5-50 chars, uppercase letters/numbers/hyphens
 * - terminalId: Required, 5-50 chars, uppercase letters/numbers/hyphens
 * - deviceName: Optional, max 255 chars
 * - location: Optional, max 255 chars
 * - deviceVersion: Optional, max 100 chars, semantic versioning format
 */
public class DeviceRequest {

    @NotBlank(message = "Till ID is required")
    @Size(min = 5, max = 50, message = "Till ID must be between 5 and 50 characters")
    @Pattern(regexp = "^[A-Z0-9\\-]+$", message = "Till ID must contain only uppercase letters, numbers, and hyphens")
    @JsonProperty("tillId")
    private String tillId;

    @NotBlank(message = "Terminal ID is required")
    @Size(min = 5, max = 50, message = "Terminal ID must be between 5 and 50 characters")
    @Pattern(regexp = "^[A-Z0-9\\-]+$", message = "Terminal ID must contain only uppercase letters, numbers, and hyphens")
    @JsonProperty("terminalId")
    private String terminalId;

    @Size(max = 255, message = "Device name must not exceed 255 characters")
    @JsonProperty("deviceName")
    private String deviceName;

    @Size(max = 255, message = "Location must not exceed 255 characters")
    @JsonProperty("location")
    private String location;

    @Size(max = 100, message = "Device version must not exceed 100 characters")
    @Pattern(regexp = "^([0-9]+\\.)*[0-9]+(\\-[a-zA-Z0-9]+)?$", message = "Device version must be in semantic versioning format (e.g., 1.0.0)")
    @JsonProperty("deviceVersion")
    private String deviceVersion;

    public DeviceRequest() {}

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

    public String getDeviceVersion() {
        return deviceVersion;
    }

    public void setDeviceVersion(String deviceVersion) {
        this.deviceVersion = deviceVersion;
    }
}
