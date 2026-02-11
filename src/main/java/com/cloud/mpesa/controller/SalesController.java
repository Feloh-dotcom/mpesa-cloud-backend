package com.cloud.mpesa.controller;

import com.cloud.mpesa.dto.SalesRequest;
import com.cloud.mpesa.dto.SalesResponse;
import com.cloud.mpesa.dto.ErrorResponse;
import com.cloud.mpesa.dto.SuccessResponse;
import com.cloud.mpesa.service.SalesService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * Sales Controller for POS
 * Receives finalized sales from desktop POS terminals
 * 
 * All endpoints return proper HTTP status codes:
 * - 200/201: Success
 * - 400: Bad request (validation error)
 * - 401: Unauthorized
 * - 403: Forbidden
 * - 404: Not found
 * - 500: Server error
 */
@RestController
@RequestMapping("/api/sales")
public class SalesController {

    private static final Logger logger = LoggerFactory.getLogger(SalesController.class);
    private final SalesService salesService;

    public SalesController(SalesService salesService) {
        this.salesService = salesService;
    }

    /**
     * Receive/submit completed sale from POS terminal
     * POST /api/sales/receive
     * POST /api/sales/submit
     * 
     * HTTP Status:
     * - 201 Created: Sale successfully persisted
     * - 200 OK: Sale was previously received (idempotent response)
     * - 400 Bad Request: Invalid sale data
     * - 401 Unauthorized: Authentication required
     * - 500 Internal Server Error: Server error
     * 
     * IDEMPOTENCY:
     * - Unique sale ID prevents duplicate processing
     * - Returns HTTP 200 if sale already received
     * - Returns HTTP 201 if sale is new
     * - Always returns sale details in response
     * 
     * Request body:
     * {
     *   "saleId": "SALE-001-20240101-120000",
     *   "totalAmount": 5000.00,
     *   "itemsCount": 3,
     *   "paymentMethod": "CASH",
     *   "customerName": "John Doe",
     *   "phoneNumber": "254712345678",
     *   "tillId": "TILL-001",
     *   "terminalId": "TERM-001",
     *   "operatorId": "OP-001",
     *   "itemsJson": "[{\"name\":\"Item1\",\"qty\":1,\"price\":2000}]"
     * }
     * 
     * Response Success - New Sale (201):
     * {
     *   "status": "SUCCESS",
     *   "message": "Sale received and persisted successfully",
     *   "data": {
     *     "id": 1,
     *     "saleId": "SALE-001-20240101-120000",
     *     "totalAmount": 5000.00,
     *     "itemsCount": 3,
     *     "paymentMethod": "CASH",
     *     "tillId": "TILL-001",
     *     "status": "COMPLETED",
     *     "createdAt": "2026-01-25T14:30:00"
     *   }
     * }
     * 
     * Response Success - Duplicate Sale (200):
     * {
     *   "status": "SUCCESS",
     *   "message": "Sale already processed (idempotent response)",
     *   "data": { ... same as above ... }
     * }
     * 
     * Response Error (400):
     * {
     *   "status": "ERROR",
     *   "message": "Sale ID is required",
     *   "timestamp": "2026-01-25T14:30:00"
     * }
     */
    @PostMapping("/receive")
    public ResponseEntity<?> receiveSale(@Valid @RequestBody SalesRequest saleRequest) {
        try {
            logger.debug("📥 Incoming sale request: {}", saleRequest.getSaleId());
            
            if (saleRequest == null) {
                logger.warn("⚠️ Sale request is null");
                return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Sale data is required"));
            }

            // LATE-ARRIVING DATA SUPPORT:
            // Record the exact time this API received the sale request
            // This allows us to detect if the sale was created much earlier (POS timestamp)
            // but arrived late due to network delays
            LocalDateTime apiReceiptTime = LocalDateTime.now();

            // Check if sale already exists (for idempotency)
            // Pass receipt timestamp to service for late-arrival detection and audit trail
            logger.debug("📤 Calling SalesService to save sale: {}", saleRequest.getSaleId());
            SalesResponse response = salesService.receiveSale(saleRequest, apiReceiptTime);
            
            // Determine if this is a new sale or duplicate
            // New sales are just created, duplicates were already in database
            boolean isNewSale = response.getCreatedAt() != null && 
                               response.getCreatedAt().isAfter(LocalDateTime.now().minusSeconds(5));

            String message = isNewSale 
                ? "Sale received and persisted successfully"
                : "Sale already processed (idempotent response)";

            HttpStatus status = isNewSale ? HttpStatus.CREATED : HttpStatus.OK;

            logger.info("✅ Sale {} {}: {} | Amount: {} | Received at: {}", 
                (isNewSale ? "CREATED" : "ACKNOWLEDGED"),
                saleRequest.getSaleId(),
                message,
                saleRequest.getTotalAmount(),
                apiReceiptTime);

            return ResponseEntity
                .status(status)
                .body(new SuccessResponse(message, response));

        } catch (RuntimeException e) {
            logger.error("❌ RuntimeException while receiving sale: {}", e.getMessage(), e);
            return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            logger.error("❌ Unexpected error receiving sale: {}", e.getMessage(), e);
            logger.error("Exception type: {}", e.getClass().getName());
            for (StackTraceElement element : e.getStackTrace()) {
                logger.error("  at {}.{}({}:{})", 
                    element.getClassName(), 
                    element.getMethodName(),
                    element.getFileName(),
                    element.getLineNumber());
            }
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error: " + e.getMessage()));
        }
    }

    /**
     * Alternative endpoint for sale submission
     * POST /api/sales/submit
     * Same as /receive but alternate naming
     * 
     * LATE-ARRIVING DATA SUPPORT:
     * This endpoint also supports late-arriving sales from POS terminals.
     * If a POS device has network issues and submits a sale created hours ago,
     * it will be accepted and marked as late-arriving in the audit trail.
     */
    @PostMapping("/submit")
    public ResponseEntity<?> submitSale(@Valid @RequestBody SalesRequest saleRequest) {
        try {
            // ========== UNMISTAKABLE POS LOGGING ==========
            logger.info("🔥🔥🔥 POS SALE RECEIVED 🔥🔥🔥");
            logger.info("  → saleId: {}", saleRequest.getSaleId());
            logger.info("  → amount: {}", saleRequest.getTotalAmount());
            logger.info("  → itemsCount: {}", saleRequest.getItemsCount());
            logger.info("  → paymentMethod: {}", saleRequest.getPaymentMethod());
            logger.info("  → terminalId: {}", saleRequest.getTerminalId());
            logger.info("  → tillId: {}", saleRequest.getTillId());
            logger.info("  → customerName: {}", saleRequest.getCustomerName());
            logger.info("  → operatorId: {}", saleRequest.getOperatorId());
            logger.info("🔥🔥🔥 Processing POS Sale 🔥🔥🔥");
            
            return receiveSale(saleRequest);
        } catch (Exception e) {
            logger.error("❌ ERROR PROCESSING POS SALE", e);
            logger.error("  → Exception Type: {}", e.getClass().getSimpleName());
            logger.error("  → Message: {}", e.getMessage());
            throw e;
        }
    }

    /**
     * Get all sales
     * GET /api/sales
     * GET /api/sales/all
     * Query params: page=0&size=20
     * 
     * HTTP Status:
     * - 200 OK: Success
     * - 401 Unauthorized: Authentication required
     * - 500 Internal Server Error
     */
    @GetMapping({"", "/all"})
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVELOPER')")
    public ResponseEntity<?> getAllSales(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            org.springframework.data.domain.Pageable pageable = 
                org.springframework.data.domain.PageRequest.of(page, size);
            var salesPage = salesService.getAllSales(pageable);

            return ResponseEntity
                .status(HttpStatus.OK)
                .body(new SuccessResponse(
                    "Sales retrieved successfully",
                    salesPage
                ));

        } catch (Exception e) {
            logger.error("Error retrieving all sales: " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Get sales by till ID
     * GET /api/sales/till/{tillId}
     * 
     * HTTP Status:
     * - 200 OK: Success
     * - 401 Unauthorized: Authentication required
     * - 404 Not Found: Till not found
     * - 500 Internal Server Error
     */
    @GetMapping("/till/{tillId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVELOPER')")
    public ResponseEntity<?> getSalesByTill(@PathVariable String tillId) {
        try {
            var sales = salesService.getSalesByTill(tillId);
            
            if (sales.isEmpty()) {
                return ResponseEntity
                    .status(HttpStatus.OK)
                    .body(new SuccessResponse(
                        "No sales found for till " + tillId,
                        sales
                    ));
            }

            return ResponseEntity
                .status(HttpStatus.OK)
                .body(new SuccessResponse(
                    "Sales for till " + tillId + " retrieved successfully",
                    sales
                ));

        } catch (Exception e) {
            logger.error("Error retrieving sales for till: " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Get sales by payment method
     * GET /api/sales/method/{paymentMethod}
     * 
     * HTTP Status:
     * - 200 OK: Success
     * - 401 Unauthorized: Authentication required
     * - 500 Internal Server Error
     */
    @GetMapping("/method/{paymentMethod}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVELOPER')")
    public ResponseEntity<?> getSalesByPaymentMethod(@PathVariable String paymentMethod) {
        try {
            var sales = salesService.getSalesByPaymentMethod(paymentMethod);
            return ResponseEntity
                .status(HttpStatus.OK)
                .body(new SuccessResponse(
                    "Sales with payment method " + paymentMethod + " retrieved successfully",
                    sales
                ));

        } catch (Exception e) {
            logger.error("Error retrieving sales by payment method: " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Get latest N sales
     * GET /api/sales/latest/{limit}
     * 
     * HTTP Status:
     * - 200 OK: Success
     * - 401 Unauthorized: Authentication required
     * - 400 Bad Request: Invalid limit
     * - 500 Internal Server Error
     */
    @GetMapping("/latest/{limit}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVELOPER')")
    public ResponseEntity<?> getLatestSales(@PathVariable int limit) {
        try {
            if (limit < 1 || limit > 1000) {
                return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Limit must be between 1 and 1000"));
            }

            var sales = salesService.getLatestSales(Math.min(limit, 1000));
            return ResponseEntity
                .status(HttpStatus.OK)
                .body(new SuccessResponse(
                    "Latest " + sales.size() + " sales retrieved successfully",
                    sales
                ));

        } catch (Exception e) {
            logger.error("Error retrieving latest sales: " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Get single sale by sale ID
     * GET /api/sales/sale/{saleId}
     * 
     * HTTP Status:
     * - 200 OK: Success
     * - 401 Unauthorized: Authentication required
     * - 404 Not Found: Sale not found
     * - 500 Internal Server Error
     */
    @GetMapping("/sale/{saleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVELOPER')")
    public ResponseEntity<?> getSaleBySaleId(@PathVariable String saleId) {
        try {
            var sale = salesService.getSaleBySaleId(saleId);

            if (sale.isEmpty()) {
                return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("Sale not found: " + saleId));
            }

            return ResponseEntity
                .status(HttpStatus.OK)
                .body(new SuccessResponse(
                    "Sale retrieved successfully",
                    sale.get()
                ));

        } catch (Exception e) {
            logger.error("Error retrieving sale: " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Health check endpoint (no authentication required)
     * GET /api/sales/health
     * 
     * HTTP Status:
     * - 200 OK: Service is healthy
     * - 500 Internal Server Error: Service error
     */
    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(new SuccessResponse("Sales API is healthy", "OK"));
    }

    /**
     * Get audit trail for a specific sale
     * GET /api/sales/{saleId}/audit-trail
     * 
     * Returns all audit records (CREATED, UPDATED, DUPLICATE_RECEIVED, RECEIVED_LATE) for a sale
     * 
     * HTTP Status:
     * - 200 OK: Audit records retrieved
     * - 401 Unauthorized: Authentication required
     * - 404 Not Found: Sale not found
     * - 500 Internal Server Error
     * 
     * Response example:
     * {
     *   "status": "SUCCESS",
     *   "message": "Audit trail retrieved successfully (2 records)",
     *   "data": [
     *     {
     *       "id": 1,
     *       "saleId": "SALE-001",
     *       "action": "CREATED",
     *       "changeReason": null,
     *       "processingTimeMs": 45,
     *       "createdAt": "2026-01-25T14:30:00"
     *     },
     *     {
     *       "id": 2,
     *       "saleId": "SALE-001",
     *       "action": "DUPLICATE_RECEIVED",
     *       "changeReason": "Idempotent request - same saleId already processed",
     *       "processingTimeMs": 12,
     *       "createdAt": "2026-01-25T14:30:15"
     *     }
     *   ]
     * }
     */
    @GetMapping("/{saleId}/audit-trail")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVELOPER')")
    public ResponseEntity<?> getAuditTrail(@PathVariable String saleId) {
        try {
            var auditRecords = salesService.getAuditTrail(saleId);

            return ResponseEntity
                .status(HttpStatus.OK)
                .body(new SuccessResponse(
                    "Audit trail retrieved successfully (" + auditRecords.size() + " records)",
                    auditRecords
                ));

        } catch (Exception e) {
            logger.error("Error retrieving audit trail: " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Get late-arriving sales
     * GET /api/sales/audit/late-arrivals
     * Query params: from=2026-01-20&to=2026-01-25
     * 
     * Returns all sales that arrived more than 24 hours after creation
     * 
     * HTTP Status:
     * - 200 OK: Late arrivals retrieved
     * - 401 Unauthorized: Authentication required
     * - 500 Internal Server Error
     * 
     * Response example:
     * {
     *   "status": "SUCCESS",
     *   "message": "3 late-arriving sales found",
     *   "data": [
     *     {
     *       "saleId": "SALE-001",
     *       "totalAmount": 5000,
     *       "delayHours": 36,
     *       "createdAt": "2026-01-24T10:00:00",
     *       "receivedAt": "2026-01-25T22:00:00"
     *     }
     *   ]
     * }
     */
    @GetMapping("/audit/late-arrivals")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVELOPER')")
    public ResponseEntity<?> getLateArrivals(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to) {
        try {
            var lateArrivals = salesService.getLateArrivals(from, to);

            return ResponseEntity
                .status(HttpStatus.OK)
                .body(new SuccessResponse(
                    lateArrivals.size() + " late-arriving sales found",
                    lateArrivals
                ));

        } catch (Exception e) {
            logger.error("Error retrieving late arrivals: " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error"));
        }
    }

    /**
     * Get duplicate submissions
     * GET /api/sales/audit/duplicates
     * 
     * Returns all sales that received duplicate submissions
     * 
     * HTTP Status:
     * - 200 OK: Duplicates retrieved
     * - 401 Unauthorized: Authentication required
     * - 500 Internal Server Error
     */
    @GetMapping("/audit/duplicates")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVELOPER')")
    public ResponseEntity<?> getDuplicateSubmissions() {
        try {
            var duplicates = salesService.getDuplicateSubmissions();

            return ResponseEntity
                .status(HttpStatus.OK)
                .body(new SuccessResponse(
                    duplicates.size() + " sales with duplicate submissions found",
                    duplicates
                ));

        } catch (Exception e) {
            logger.error("Error retrieving duplicates: " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error"));
        }
    }

}
