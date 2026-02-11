package com.cloud.mpesa.repository;

import com.cloud.mpesa.entity.SalesAuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Sales Audit Repository
 * Manages persistence and retrieval of audit trail records
 */
@Repository
public interface SalesAuditRepository extends JpaRepository<SalesAuditEntity, Long> {

    // Find all audit records for a specific sale
    List<SalesAuditEntity> findBySaleIdOrderByCreatedAtDesc(String saleId);

    // Find all audit records for a specific sales entity
    List<SalesAuditEntity> findBySalesIdOrderByCreatedAtDesc(Long salesId);

    // Find all audit records by action type
    List<SalesAuditEntity> findByActionOrderByCreatedAtDesc(String action);

    // Find duplicate submissions for a specific sale
    List<SalesAuditEntity> findBySaleIdAndActionOrderByCreatedAtDesc(String saleId, String action);

    // Find late-arriving sales within date range
    @Query("SELECT a FROM SalesAuditEntity a " +
           "WHERE a.action = 'RECEIVED_LATE' " +
           "AND a.createdAt BETWEEN :startDate AND :endDate " +
           "ORDER BY a.createdAt DESC")
    List<SalesAuditEntity> findLateArrivingSales(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    // Find all audit records within date range
    List<SalesAuditEntity> findByCreatedAtBetweenOrderByCreatedAtDesc(
        LocalDateTime startDate,
        LocalDateTime endDate
    );

    // Count audit records by action type
    long countByAction(String action);

    // Count duplicate submissions
    long countBySaleIdAndAction(String saleId, String action);

    // Find all audit records by changed_by user
    List<SalesAuditEntity> findByChangedByOrderByCreatedAtDesc(String changedBy);
}
