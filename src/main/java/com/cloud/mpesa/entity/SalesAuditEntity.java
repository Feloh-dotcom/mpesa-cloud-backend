package com.cloud.mpesa.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Sales Audit Entity - Maintains complete audit trail of all sales changes
 * 
 * AUDIT TRAIL TRACKS:
 * - CREATED: When a new sale is first recorded
 * - UPDATED: When an existing sale is modified
 * - DUPLICATE_RECEIVED: When a duplicate sale ID is submitted (accepted, not persisted)
 * - RECEIVED_LATE: When a sale arrives after expected processing window
 * 
 * Provides complete traceability for compliance, debugging, and analysis
 */
@Entity
@Table(name = "sales_audit", indexes = {
    @Index(name = "idx_audit_sale_id", columnList = "sale_id"),
    @Index(name = "idx_audit_sales_id", columnList = "sales_id"),
    @Index(name = "idx_audit_action", columnList = "action"),
    @Index(name = "idx_audit_created_at", columnList = "created_at DESC")
})
@Access(AccessType.FIELD)
public class SalesAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "sale_id", nullable = false, length = 100)
    private String saleId;

    @Column(name = "sales_id")
    private Long salesId;

    @Column(name = "action", nullable = false, length = 50)
    private String action; // CREATED, UPDATED, DUPLICATE_RECEIVED, RECEIVED_LATE

    @Column(name = "old_status", length = 20)
    private String oldStatus;

    @Column(name = "new_status", length = 20)
    private String newStatus;

    @Column(name = "changed_by", length = 100)
    private String changedBy; // User or SYSTEM

    @Column(name = "change_reason", length = 255)
    private String changeReason;

    @Column(name = "total_amount", precision = 15, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "source_ip_address", length = 45)
    private String sourceIpAddress;

    @Column(name = "request_timestamp")
    private LocalDateTime requestTimestamp;

    @Column(name = "processing_time_ms")
    private Integer processingTimeMs;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (changedBy == null) {
            changedBy = "SYSTEM";
        }
    }

    // Constructors
    public SalesAuditEntity() {}

    public SalesAuditEntity(String saleId, Long salesId, String action, String changedBy) {
        this.saleId = saleId;
        this.salesId = salesId;
        this.action = action;
        this.changedBy = changedBy;
    }

    // Builder pattern for easy construction
    public static SalesAuditEntity created(String saleId, Long salesId, BigDecimal amount) {
        SalesAuditEntity audit = new SalesAuditEntity();
        audit.saleId = saleId;
        audit.salesId = salesId;
        audit.action = "CREATED";
        audit.newStatus = "COMPLETED";
        audit.totalAmount = amount;
        audit.changedBy = "SYSTEM";
        return audit;
    }

    public static SalesAuditEntity duplicateReceived(String saleId, Long salesId) {
        SalesAuditEntity audit = new SalesAuditEntity();
        audit.saleId = saleId;
        audit.salesId = salesId;
        audit.action = "DUPLICATE_RECEIVED";
        audit.changeReason = "Idempotent request - same saleId already processed";
        audit.changedBy = "SYSTEM";
        return audit;
    }

    public static SalesAuditEntity receivedLate(String saleId, Long salesId, long delayMs) {
        SalesAuditEntity audit = new SalesAuditEntity();
        audit.saleId = saleId;
        audit.salesId = salesId;
        audit.action = "RECEIVED_LATE";
        audit.changeReason = "Sale received " + delayMs + "ms after original timestamp";
        audit.changedBy = "SYSTEM";
        return audit;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSaleId() {
        return saleId;
    }

    public void setSaleId(String saleId) {
        this.saleId = saleId;
    }

    public Long getSalesId() {
        return salesId;
    }

    public void setSalesId(Long salesId) {
        this.salesId = salesId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(String oldStatus) {
        this.oldStatus = oldStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getSourceIpAddress() {
        return sourceIpAddress;
    }

    public void setSourceIpAddress(String sourceIpAddress) {
        this.sourceIpAddress = sourceIpAddress;
    }

    public LocalDateTime getRequestTimestamp() {
        return requestTimestamp;
    }

    public void setRequestTimestamp(LocalDateTime requestTimestamp) {
        this.requestTimestamp = requestTimestamp;
    }

    public Integer getProcessingTimeMs() {
        return processingTimeMs;
    }

    public void setProcessingTimeMs(Integer processingTimeMs) {
        this.processingTimeMs = processingTimeMs;
    }

    @Override
    public String toString() {
        return "SalesAuditEntity{" +
                "id=" + id +
                ", saleId='" + saleId + '\'' +
                ", action='" + action + '\'' +
                ", changedBy='" + changedBy + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
