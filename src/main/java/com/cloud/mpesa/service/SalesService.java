package com.cloud.mpesa.service;

import com.cloud.mpesa.dto.SalesRequest;
import com.cloud.mpesa.dto.SalesResponse;
import com.cloud.mpesa.entity.SalesAuditEntity;
import com.cloud.mpesa.entity.SalesEntity;
import com.cloud.mpesa.repository.SalesAuditRepository;
import com.cloud.mpesa.repository.SalesRepository;
import com.cloud.mpesa.websocket.SalesWebSocketHandler;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Sales Service
 * Handles sales storage, retrieval, and real-time broadcasting
 * Completely independent from M-Pesa payment logic
 * 
 * LATE-ARRIVING DATA & AUDIT TRAIL:
 * - Accepts sales arriving after normal processing window (configurable)
 * - Records precise timestamp when sale is received at API
 * - Maintains complete audit trail of all sales events
 * - Tracks duplicates and late arrivals for compliance
 * 
 * BACKEND AS AUTHORITATIVE SOURCE:
 * - All sales validated and persisted in Backend
 * - Sales status is single source of truth for transaction state
 * - Device metrics updated when sales are processed
 */
@Service
public class SalesService {

    private static final Logger logger = Logger.getLogger(SalesService.class.getName());
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // Late-arriving data window: 24 hours (configurable)
    private static final long LATE_ARRIVAL_THRESHOLD_HOURS = 24;

    private final SalesRepository salesRepository;
    private final SalesAuditRepository auditRepository;
    private final SalesWebSocketHandler webSocketHandler;
    private final DeviceService deviceService;

    public SalesService(SalesRepository salesRepository,
                       SalesAuditRepository auditRepository,
                       SalesWebSocketHandler webSocketHandler,
                       DeviceService deviceService) {
        this.salesRepository = salesRepository;
        this.auditRepository = auditRepository;
        this.webSocketHandler = webSocketHandler;
        this.deviceService = deviceService;
    }

    /**
     * Receive and store completed sale from POS
     * Validates sale and broadcasts to all connected dashboards
     * 
     * LATE-ARRIVING DATA:
     * - Accepts sales up to 24 hours after created_at timestamp
     * - Logs late arrivals in audit trail for analysis
     * - Continues processing regardless of arrival delay
     * 
     * DUPLICATE HANDLING:
     * - Implements idempotent behavior using unique sale ID
     * - If sale already received, returns existing sale with success response
     * - Prevents duplicate processing and storage
     * - Records duplicate in audit trail
     * 
     * AUDIT TRAIL:
     * - Records CREATED when sale is first persisted
     * - Records DUPLICATE_RECEIVED when duplicate is submitted
     * - Records RECEIVED_LATE when sale arrives after threshold
     * - Maintains precise timestamps and processing metadata
     * 
     * @param saleRequest Sale data from POS terminal
     * @param receivedAtTimestamp When the sale was received at the API
     * @return SalesResponse with saved sale details
     * @throws RuntimeException if validation fails
     */
    @Transactional
    public SalesResponse receiveSale(SalesRequest saleRequest, LocalDateTime receivedAtTimestamp) {
        long startTime = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();
        
        try {
            // Validate sale
            if (saleRequest.getSaleId() == null || saleRequest.getSaleId().isEmpty()) {
                throw new RuntimeException("Sale ID is required");
            }

            if (saleRequest.getTillId() == null || saleRequest.getTillId().isEmpty()) {
                throw new RuntimeException("Till ID is required");
            }

            if (saleRequest.getTotalAmount() == null || saleRequest.getTotalAmount().signum() <= 0) {
                throw new RuntimeException("Total amount must be greater than 0");
            }

            // IDEMPOTENCY: Check if sale already exists (prevent duplicates)
            Optional<SalesEntity> existingSale = salesRepository.findBySaleId(saleRequest.getSaleId());
            if (existingSale.isPresent()) {
                SalesEntity sale = existingSale.get();
                
                // AUDIT: Log duplicate submission
                recordAuditTrail(
                    saleRequest.getSaleId(),
                    sale.getId(),
                    "DUPLICATE_RECEIVED",
                    null,
                    null,
                    "Idempotent request - same saleId already processed",
                    saleRequest.getTotalAmount(),
                    now,
                    System.currentTimeMillis() - startTime
                );
                
                logger.info("Sale already processed (idempotent response): " + saleRequest.getSaleId());
                return entityToResponse(sale);
            }

            // Create and save sales entity
            SalesEntity sales = new SalesEntity();
            sales.setSaleId(saleRequest.getSaleId());
            sales.setTotalAmount(saleRequest.getTotalAmount());
            sales.setItemsCount(saleRequest.getItemsCount() != null ? saleRequest.getItemsCount() : 0);
            sales.setPaymentMethod(saleRequest.getPaymentMethod() != null ? saleRequest.getPaymentMethod() : "CASH");
            sales.setCustomerName(saleRequest.getCustomerName());
            sales.setPhoneNumber(saleRequest.getPhoneNumber());
            sales.setTillId(saleRequest.getTillId());
            sales.setTerminalId(saleRequest.getTerminalId());
            sales.setOperatorId(saleRequest.getOperatorId());
            sales.setNotes(saleRequest.getNotes());
            sales.setItemsJson(saleRequest.getItemsJson());
            sales.setStatus("COMPLETED");
            
            // Record when sale was received at API (for late-arrival detection)
            sales.setReceivedAt(receivedAtTimestamp != null ? receivedAtTimestamp : now);

            // Persist to database
            SalesEntity savedSale = salesRepository.save(sales);
            logger.info("Sale persisted successfully: " + savedSale.getSaleId() 
                + " | Amount: " + savedSale.getTotalAmount() 
                + " | Till: " + savedSale.getTillId()
                + " | Received: " + savedSale.getReceivedAt());

            // Check if sale is late-arriving (created timestamp is more than threshold hours old)
            boolean isLateArrival = isLateArrival(savedSale.getCreatedAt());
            
            // AUDIT: Record sale creation
            recordAuditTrail(
                saleRequest.getSaleId(),
                savedSale.getId(),
                isLateArrival ? "RECEIVED_LATE" : "CREATED",
                null,
                "COMPLETED",
                isLateArrival ? "Sale received late (created " + getHoursDifference(savedSale.getCreatedAt(), now) + " hours ago)" : null,
                saleRequest.getTotalAmount(),
                now,
                System.currentTimeMillis() - startTime
            );
            
            if (isLateArrival) {
                logger.warning("Late-arriving sale: " + saleRequest.getSaleId() 
                    + " (created " + getHoursDifference(savedSale.getCreatedAt(), now) + " hours ago)");
            }

            // Update device metrics (non-blocking)
            try {
                deviceService.incrementTransactionCount(saleRequest.getTillId(), saleRequest.getTotalAmount());
                logger.info("Device metrics updated for till: " + saleRequest.getTillId());
            } catch (Exception e) {
                logger.warning("Failed to update device metrics: " + e.getMessage());
                // Don't fail the sale if device update fails - sale already persisted
            }

            // Broadcast to all connected dashboard clients (non-blocking)
            broadcastSaleToClients(savedSale);

            // Return success response with saved sale details
            return entityToResponse(savedSale);

        } catch (Exception e) {
            logger.severe("Error storing sale: " + e.getMessage());
            throw new RuntimeException("Failed to store sale: " + e.getMessage());
        }
    }

    /**
     * Overloaded method for backward compatibility (uses current time)
     */
    @Transactional
    public SalesResponse receiveSale(SalesRequest saleRequest) {
        return receiveSale(saleRequest, LocalDateTime.now());
    }

    /**
     * Check if sale is late-arriving (created more than threshold hours ago)
     */
    private boolean isLateArrival(LocalDateTime createdAt) {
        LocalDateTime now = LocalDateTime.now();
        long hoursDifference = ChronoUnit.HOURS.between(createdAt, now);
        return hoursDifference > LATE_ARRIVAL_THRESHOLD_HOURS;
    }

    /**
     * Get hours difference between two timestamps
     */
    private long getHoursDifference(LocalDateTime from, LocalDateTime to) {
        return ChronoUnit.HOURS.between(from, to);
    }

    /**
     * Record audit trail entry
     */
    private void recordAuditTrail(String saleId, Long salesId, String action, String oldStatus, 
                                 String newStatus, String changeReason, BigDecimal totalAmount,
                                 LocalDateTime requestTimestamp, long processingTimeMs) {
        try {
            SalesAuditEntity audit = new SalesAuditEntity();
            audit.setSaleId(saleId);
            audit.setSalesId(salesId);
            audit.setAction(action);
            audit.setOldStatus(oldStatus);
            audit.setNewStatus(newStatus);
            audit.setChangeReason(changeReason);
            audit.setTotalAmount(totalAmount);
            audit.setChangedBy("SYSTEM");
            audit.setRequestTimestamp(requestTimestamp);
            audit.setProcessingTimeMs((int) processingTimeMs);
            
            auditRepository.save(audit);
            logger.info("Audit trail recorded: " + action + " for sale: " + saleId);
        } catch (Exception e) {
            logger.warning("Failed to record audit trail: " + e.getMessage());
            // Don't fail the main operation if audit fails
        }
    }

    /**
     * Get all sales (paginated)
     */
    public Page<SalesResponse> getAllSales(Pageable pageable) {
        Page<SalesEntity> salesPage = salesRepository.findAll(pageable);
        List<SalesResponse> responses = salesPage.getContent().stream()
                .map(this::entityToResponse)
                .collect(Collectors.toList());
        return new PageImpl<>(responses, pageable, salesPage.getTotalElements());
    }

    /**
     * Get sales for specific till
     */
    public List<SalesResponse> getSalesByTill(String tillId) {
        List<SalesEntity> sales = salesRepository.findByTillIdOrderByCreatedAtDesc(tillId);
        return sales.stream()
                .map(this::entityToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get sales within date range
     */
    public List<SalesResponse> getSalesByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        List<SalesEntity> sales = salesRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(startDate, endDate);
        return sales.stream()
                .map(this::entityToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get sales by till and date range
     */
    public List<SalesResponse> getSalesByTillAndDateRange(String tillId, LocalDateTime startDate, LocalDateTime endDate) {
        List<SalesEntity> sales = salesRepository.findByTillIdAndCreatedAtBetweenOrderByCreatedAtDesc(tillId, startDate, endDate);
        return sales.stream()
                .map(this::entityToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get sales by payment method
     */
    public List<SalesResponse> getSalesByPaymentMethod(String paymentMethod) {
        List<SalesEntity> sales = salesRepository.findByPaymentMethodOrderByCreatedAtDesc(paymentMethod);
        return sales.stream()
                .map(this::entityToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get latest N sales
     */
    public List<SalesResponse> getLatestSales(int limit) {
        List<SalesEntity> sales = salesRepository.findLatestSales(limit);
        return sales.stream()
                .map(this::entityToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get sales since a specific time (for real-time updates)
     */
    public List<SalesResponse> getSalesSince(LocalDateTime since) {
        List<SalesEntity> sales = salesRepository.findSalesAfter(since);
        return sales.stream()
                .map(this::entityToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get single sale by ID
     */
    public Optional<SalesResponse> getSaleById(Long id) {
        return salesRepository.findById(id)
                .map(this::entityToResponse);
    }

    /**
     * Get single sale by sale ID
     */
    public Optional<SalesResponse> getSaleBySaleId(String saleId) {
        return salesRepository.findBySaleId(saleId)
                .map(this::entityToResponse);
    }

    /**
     * Get sales count for date range
     */
    public long countSalesByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return salesRepository.countByCreatedAtBetween(startDate, endDate);
    }

    /**
     * Convert entity to response DTO
     */
    private SalesResponse entityToResponse(SalesEntity entity) {
        SalesResponse response = new SalesResponse();
        response.setId(entity.getId());
        response.setSaleId(entity.getSaleId());
        response.setTotalAmount(entity.getTotalAmount());
        response.setItemsCount(entity.getItemsCount());
        response.setPaymentMethod(entity.getPaymentMethod());
        response.setCustomerName(entity.getCustomerName());
        response.setPhoneNumber(entity.getPhoneNumber());
        response.setTillId(entity.getTillId());
        response.setTerminalId(entity.getTerminalId());
        response.setOperatorId(entity.getOperatorId());
        response.setItemsJson(entity.getItemsJson());
        response.setItemNames(extractItemNames(entity.getItemsJson()));
        response.setStatus(entity.getStatus());
        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());
        return response;
    }

    /**
     * Extract a concise, human-readable list of item names from the stored JSON payload.
     */
    private String extractItemNames(String itemsJson) {
        if (itemsJson == null || itemsJson.isBlank()) {
            return null;
        }

        try {
            var items = objectMapper.readValue(itemsJson, new TypeReference<List<Map<String, Object>>>() {});
            var names = items.stream()
                .map(item -> {
                    Object name = item.getOrDefault("name", item.get("productName"));
                    return name != null ? name.toString().trim() : null;
                })
                .filter(Objects::nonNull)
                .filter(name -> !name.isBlank())
                .collect(Collectors.toList());

            if (names.isEmpty()) {
                return null;
            }

            if (names.size() <= 3) {
                return String.join(", ", names);
            }

            return String.join(", ", names.subList(0, 3)) + " +" + (names.size() - 3) + " more";
        } catch (Exception e) {
            logger.warning("Failed to parse itemsJson for sale items: " + e.getMessage());
            return null;
        }
    }

    /**
     * Get audit trail for a specific sale by sale ID
     * Returns all audit records (CREATED, UPDATED, DUPLICATE_RECEIVED, RECEIVED_LATE)
     */
    public List<Map<String, Object>> getAuditTrail(String saleId) {
        try {
            var auditRecords = auditRepository.findBySaleIdOrderByCreatedAtDesc(saleId);
            return auditRecords.stream().map(audit -> {
                Map<String, Object> map = new java.util.HashMap<>();
                map.put("id", audit.getId());
                map.put("saleId", audit.getSaleId());
                map.put("action", audit.getAction());
                map.put("oldStatus", audit.getOldStatus());
                map.put("newStatus", audit.getNewStatus());
                map.put("changeReason", audit.getChangeReason());
                map.put("totalAmount", audit.getTotalAmount());
                map.put("changedBy", audit.getChangedBy());
                map.put("processingTimeMs", audit.getProcessingTimeMs());
                map.put("createdAt", audit.getCreatedAt());
                return map;
            }).collect(java.util.stream.Collectors.toList());
        } catch (Exception e) {
            logger.warning("Error retrieving audit trail for sale " + saleId + ": " + e.getMessage());
            return java.util.Collections.emptyList();
        }
    }

    /**
     * Get all late-arriving sales
     * Late-arriving = sales that arrived more than LATE_ARRIVAL_THRESHOLD_HOURS after creation
     */
    public List<Map<String, Object>> getLateArrivals(String fromDate, String toDate) {
        try {
            java.time.LocalDateTime from = null;
            java.time.LocalDateTime to = null;

            // Parse date parameters if provided
            if (fromDate != null && !fromDate.isEmpty()) {
                from = java.time.LocalDate.parse(fromDate).atStartOfDay();
            } else {
                from = java.time.LocalDateTime.now().minusDays(7); // Default: last 7 days
            }

            if (toDate != null && !toDate.isEmpty()) {
                to = java.time.LocalDate.parse(toDate).plusDays(1).atStartOfDay();
            } else {
                to = java.time.LocalDateTime.now().plusDays(1);
            }

            // Find all RECEIVED_LATE audit records in date range
            var lateArrivalAudits = auditRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(from, to)
                .stream()
                .filter(a -> "RECEIVED_LATE".equals(a.getAction()))
                .collect(java.util.stream.Collectors.toList());

            // For each late arrival audit, get the corresponding sale details
            return lateArrivalAudits.stream().map(audit -> {
                var sale = salesRepository.findById(audit.getSalesId());
                Map<String, Object> map = new java.util.HashMap<>();
                if (sale.isPresent()) {
                    SalesEntity s = sale.get();
                    map.put("saleId", s.getSaleId());
                    map.put("totalAmount", s.getTotalAmount());
                    map.put("createdAt", s.getCreatedAt());
                    map.put("receivedAt", s.getReceivedAt());
                    long delayHours = ChronoUnit.HOURS.between(s.getCreatedAt(), s.getReceivedAt());
                    map.put("delayHours", delayHours);
                    map.put("changeReason", audit.getChangeReason());
                }
                return map;
            }).collect(java.util.stream.Collectors.toList());

        } catch (Exception e) {
            logger.warning("Error retrieving late arrivals: " + e.getMessage());
            return java.util.Collections.emptyList();
        }
    }

    /**
     * Get all sales with duplicate submissions
     * Returns sales that have multiple DUPLICATE_RECEIVED audit records
     */
    public List<Map<String, Object>> getDuplicateSubmissions() {
        try {
            // Find all DUPLICATE_RECEIVED audit records
            var duplicateAudits = auditRepository.findByActionOrderByCreatedAtDesc("DUPLICATE_RECEIVED");

            // Group by saleId and count
            var groupedDuplicates = duplicateAudits.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                    SalesAuditEntity::getSaleId,
                    java.util.stream.Collectors.toList()
                ));

            // Convert to response format
            return groupedDuplicates.entrySet().stream().map(entry -> {
                String saleId = entry.getKey();
                List<SalesAuditEntity> audits = entry.getValue();
                
                var sale = salesRepository.findBySaleId(saleId);
                Map<String, Object> map = new java.util.HashMap<>();
                
                if (sale.isPresent()) {
                    SalesEntity s = sale.get();
                    map.put("saleId", s.getSaleId());
                    map.put("totalAmount", s.getTotalAmount());
                    map.put("duplicateCount", audits.size());
                    map.put("firstCreated", s.getCreatedAt());
                    map.put("lastDuplicate", audits.get(0).getCreatedAt()); // Most recent
                    map.put("duplicates", audits.stream()
                        .map(a -> new java.util.HashMap<String, Object>() {{
                            put("receivedAt", a.getCreatedAt());
                            put("changeReason", a.getChangeReason());
                        }})
                        .collect(java.util.stream.Collectors.toList())
                    );
                }
                return map;
            }).collect(java.util.stream.Collectors.toList());

        } catch (Exception e) {
            logger.warning("Error retrieving duplicate submissions: " + e.getMessage());
            return java.util.Collections.emptyList();
        }
    }

    /**
     * Broadcast new sale to all connected dashboard clients
     */
    private void broadcastSaleToClients(SalesEntity sale) {
        try {
            SalesResponse response = entityToResponse(sale);
            String jsonSale = objectMapper.writeValueAsString(response);
            webSocketHandler.broadcastSale(jsonSale);
            logger.info("Sale broadcasted to dashboard clients: " + sale.getSaleId());
        } catch (Exception e) {
            logger.warning("Error broadcasting sale to clients: " + e.getMessage());
        }
    }
}
