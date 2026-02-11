package com.cloud.mpesa.repository;

import com.cloud.mpesa.entity.DeviceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Device Repository
 * Handles database operations for POS device/terminal entities
 */
@Repository
public interface DeviceRepository extends JpaRepository<DeviceEntity, Long> {

    /**
     * Find device by till ID (unique identifier)
     */
    Optional<DeviceEntity> findByTillId(String tillId);

    /**
     * Find device by terminal ID
     */
    Optional<DeviceEntity> findByTerminalId(String terminalId);

    /**
     * Find all active devices
     */
    List<DeviceEntity> findByStatus(String status);

    /**
     * Find all connected devices
     */
    List<DeviceEntity> findByIsConnected(Boolean isConnected);

    /**
     * Find all active and connected devices
     */
    List<DeviceEntity> findByStatusAndIsConnected(String status, Boolean isConnected);

    /**
     * Find devices by location
     */
    List<DeviceEntity> findByLocation(String location);

    /**
     * Count devices by status
     */
    @Query("SELECT COUNT(d) FROM DeviceEntity d WHERE d.status = :status")
    long countByStatus(@Param("status") String status);

    /**
     * Check if till is already registered
     */
    @Query("SELECT CASE WHEN COUNT(d) > 0 THEN true ELSE false END FROM DeviceEntity d WHERE d.tillId = :tillId")
    boolean existsByTillId(@Param("tillId") String tillId);

    /**
     * Find all devices with specific version
     */
    List<DeviceEntity> findByDeviceVersion(String deviceVersion);

    /**
     * Get total transaction count across all devices
     */
    @Query("SELECT COALESCE(SUM(d.totalTransactions), 0) FROM DeviceEntity d")
    Long getTotalTransactionsAcrossAllDevices();

    /**
     * Get total sales amount across all devices
     */
    @Query("SELECT COALESCE(SUM(d.totalSalesAmount), 0) FROM DeviceEntity d")
    java.math.BigDecimal getTotalSalesAcrossAllDevices();
}
