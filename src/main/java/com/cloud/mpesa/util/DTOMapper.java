package com.cloud.mpesa.util;

import com.cloud.mpesa.dto.C2BPaymentRequest;
import com.cloud.mpesa.dto.DeviceRequest;
import com.cloud.mpesa.dto.SalesRequest;
import com.cloud.mpesa.entity.DeviceEntity;
import com.cloud.mpesa.entity.PaymentEntity;
import com.cloud.mpesa.entity.SalesEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO to Entity Mapper
 * 
 * Maps Data Transfer Objects to JPA entities
 * Handles data transformation and field mapping
 * 
 * Supports mapping:
 * - SalesRequest → SalesEntity
 * - DeviceRequest → DeviceEntity
 * - C2BPaymentRequest → PaymentEntity
 */
@Slf4j
@Component
public class DTOMapper {

    /**
     * Map SalesRequest DTO to SalesEntity
     * 
     * @param salesRequest DTO with validation
     * @return SalesEntity ready for persistence
     */
    public SalesEntity mapSalesRequestToEntity(SalesRequest salesRequest) {
        if (salesRequest == null) {
            throw new IllegalArgumentException("SalesRequest cannot be null");
        }

        SalesEntity salesEntity = new SalesEntity();
        
        // Required fields
        salesEntity.setSaleId(salesRequest.getSaleId());
        salesEntity.setTotalAmount(salesRequest.getTotalAmount());
        salesEntity.setItemsCount(salesRequest.getItemsCount());
        salesEntity.setPaymentMethod(salesRequest.getPaymentMethod());
        salesEntity.setTillId(salesRequest.getTillId());
        
        // Optional fields
        if (salesRequest.getCustomerName() != null) {
            salesEntity.setCustomerName(salesRequest.getCustomerName());
        }
        if (salesRequest.getPhoneNumber() != null) {
            salesEntity.setPhoneNumber(salesRequest.getPhoneNumber());
        }
        if (salesRequest.getTerminalId() != null) {
            salesEntity.setTerminalId(salesRequest.getTerminalId());
        }
        if (salesRequest.getOperatorId() != null) {
            salesEntity.setOperatorId(salesRequest.getOperatorId());
        }
        if (salesRequest.getNotes() != null) {
            salesEntity.setNotes(salesRequest.getNotes());
        }
        if (salesRequest.getItemsJson() != null) {
            salesEntity.setItemsJson(salesRequest.getItemsJson());
        }
        
        // Set defaults
        salesEntity.setStatus("COMPLETED");
        salesEntity.setCreatedAt(LocalDateTime.now());
        salesEntity.setUpdatedAt(LocalDateTime.now());
        
        log.info("Mapped SalesRequest [{}] to SalesEntity", salesRequest.getSaleId());
        return salesEntity;
    }

    /**
     * Map DeviceRequest DTO to DeviceEntity
     * 
     * @param deviceRequest DTO with validation
     * @return DeviceEntity ready for persistence
     */
    public DeviceEntity mapDeviceRequestToEntity(DeviceRequest deviceRequest) {
        if (deviceRequest == null) {
            throw new IllegalArgumentException("DeviceRequest cannot be null");
        }

        DeviceEntity deviceEntity = new DeviceEntity();
        
        // Required fields
        deviceEntity.setTillId(deviceRequest.getTillId());
        deviceEntity.setTerminalId(deviceRequest.getTerminalId());
        
        // Optional fields
        if (deviceRequest.getDeviceName() != null) {
            deviceEntity.setDeviceName(deviceRequest.getDeviceName());
        }
        if (deviceRequest.getLocation() != null) {
            deviceEntity.setLocation(deviceRequest.getLocation());
        }
        if (deviceRequest.getDeviceVersion() != null) {
            deviceEntity.setDeviceVersion(deviceRequest.getDeviceVersion());
        }
        
        // Set defaults
        deviceEntity.setStatus("ACTIVE");
        deviceEntity.setCreatedAt(LocalDateTime.now());
        deviceEntity.setUpdatedAt(LocalDateTime.now());
        
        log.info("Mapped DeviceRequest [{}] to DeviceEntity", deviceRequest.getTillId());
        return deviceEntity;
    }

    /**
     * Map C2BPaymentRequest DTO to PaymentEntity
     * 
     * @param paymentRequest DTO with validation
     * @return PaymentEntity ready for persistence
     */
    public PaymentEntity mapPaymentRequestToEntity(C2BPaymentRequest paymentRequest) {
        if (paymentRequest == null) {
            throw new IllegalArgumentException("C2BPaymentRequest cannot be null");
        }

        PaymentEntity paymentEntity = new PaymentEntity();
        
        // Required fields
        paymentEntity.setPhoneNumber(paymentRequest.getPhoneNumber());
        paymentEntity.setAmount(paymentRequest.getAmount());
        paymentEntity.setTillNumber(paymentRequest.getTillNumber());
        paymentEntity.setShortCode(paymentRequest.getShortCode());
        
        // Optional fields
        if (paymentRequest.getAccountReference() != null) {
            paymentEntity.setAccountReference(paymentRequest.getAccountReference());
        }
        if (paymentRequest.getDescription() != null) {
            paymentEntity.setDescription(paymentRequest.getDescription());
        }
        
        // Set defaults
        paymentEntity.setStatus("INITIATED");
        paymentEntity.setCreatedAt(LocalDateTime.now());
        
        log.info("Mapped C2BPaymentRequest [{}] to PaymentEntity", paymentRequest.getPhoneNumber());
        return paymentEntity;
    }

    /**
     * Validate and map with error handling
     * 
     * @param salesRequest DTO
     * @return SalesEntity or throws exception with details
     */
    public SalesEntity mapAndValidateSalesRequest(SalesRequest salesRequest) {
        validateSalesRequest(salesRequest);
        return mapSalesRequestToEntity(salesRequest);
    }

    /**
     * Validate and map with error handling
     * 
     * @param deviceRequest DTO
     * @return DeviceEntity or throws exception with details
     */
    public DeviceEntity mapAndValidateDeviceRequest(DeviceRequest deviceRequest) {
        validateDeviceRequest(deviceRequest);
        return mapDeviceRequestToEntity(deviceRequest);
    }

    /**
     * Validate and map with error handling
     * 
     * @param paymentRequest DTO
     * @return PaymentEntity or throws exception with details
     */
    public PaymentEntity mapAndValidatePaymentRequest(C2BPaymentRequest paymentRequest) {
        validatePaymentRequest(paymentRequest);
        return mapPaymentRequestToEntity(paymentRequest);
    }

    /**
     * Additional business logic validation for SalesRequest
     */
    private void validateSalesRequest(SalesRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("SalesRequest cannot be null");
        }

        // Amount and items count consistency check
        if (request.getItemsCount() > 0 && (request.getTotalAmount() == null || request.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0)) {
            throw new IllegalArgumentException("Total amount must be greater than 0 when items are present");
        }

        // Phone number format validation (if provided)
        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isEmpty()) {
            if (!isValidPhoneNumber(request.getPhoneNumber())) {
                throw new IllegalArgumentException("Invalid phone number format");
            }
        }

        log.debug("SalesRequest validation passed for: {}", request.getSaleId());
    }

    /**
     * Additional business logic validation for DeviceRequest
     */
    private void validateDeviceRequest(DeviceRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("DeviceRequest cannot be null");
        }

        // Till ID and Terminal ID should be different
        if (request.getTillId() != null && request.getTerminalId() != null) {
            if (request.getTillId().equals(request.getTerminalId())) {
                throw new IllegalArgumentException("Till ID and Terminal ID must be different");
            }
        }

        log.debug("DeviceRequest validation passed for: {}", request.getTillId());
    }

    /**
     * Additional business logic validation for PaymentRequest
     */
    private void validatePaymentRequest(C2BPaymentRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("C2BPaymentRequest cannot be null");
        }

        // Phone number must be valid
        if (!isValidPhoneNumber(request.getPhoneNumber())) {
            throw new IllegalArgumentException("Invalid phone number format: " + request.getPhoneNumber());
        }

        // Amount must be reasonable for M-Pesa
        if (request.getAmount().compareTo(new BigDecimal("1")) < 0) {
            throw new IllegalArgumentException("Amount must be at least 1.00");
        }

        log.debug("PaymentRequest validation passed for: {}", request.getPhoneNumber());
    }

    /**
     * Helper method to validate Kenyan phone numbers
     * 
     * Supports formats:
     * - 254712345678 (with country code)
     * - 0712345678 (with leading zero)
     * - +254712345678 (with + and country code)
     */
    private boolean isValidPhoneNumber(String phone) {
        if (phone == null || phone.isEmpty()) {
            return false;
        }

        // Remove whitespace
        phone = phone.replaceAll("\\s", "");

        // Check format
        return phone.matches("^(\\+?254|0)[0-9]{9}$");
    }
}
