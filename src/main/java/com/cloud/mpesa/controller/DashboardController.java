package com.cloud.mpesa.controller;

import com.cloud.mpesa.dto.SalesResponse;
import com.cloud.mpesa.service.SalesService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Dashboard Controller
 * Provides sales data to remote dashboards (mobile/laptop)
 * Requires JWT authentication
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private static final Logger logger = Logger.getLogger(DashboardController.class.getName());
    private final SalesService salesService;

    public DashboardController(SalesService salesService) {
        this.salesService = salesService;
    }

    /**
     * Get dashboard summary
     * GET /api/dashboard/summary
     * Security: JWT required
     */
    @GetMapping("/summary")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getDashboardSummary() {
        try {
            LocalDateTime startOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
            LocalDateTime endOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

            long todayCount = salesService.countSalesByDateRange(startOfDay, endOfDay);
            List<SalesResponse> todaySales = salesService.getSalesByDateRange(startOfDay, endOfDay);

            // Calculate totals
            double totalAmount = todaySales.stream()
                    .mapToDouble(s -> s.getTotalAmount().doubleValue())
                    .sum();

            int totalItems = todaySales.stream()
                    .mapToInt(SalesResponse::getItemsCount)
                    .sum();

            // Count by payment method
            Map<String, Long> paymentMethodCount = new HashMap<>();
            todaySales.forEach(sale ->
                paymentMethodCount.merge(sale.getPaymentMethod(), 1L, Long::sum)
            );

            Map<String, Object> summary = new HashMap<>();
            summary.put("date", LocalDate.now());
            summary.put("totalSales", todayCount);
            summary.put("totalAmount", totalAmount);
            summary.put("totalItems", totalItems);
            summary.put("paymentMethods", paymentMethodCount);
            summary.put("averageTransaction", todayCount > 0 ? totalAmount / todayCount : 0);

            return ResponseEntity.ok(new DashboardController.SuccessResponse(
                "Dashboard summary retrieved successfully",
                summary
            ));

        } catch (Exception e) {
            logger.severe("Error retrieving dashboard summary: " + e.getMessage());
            return ResponseEntity.status(500).body(
                new DashboardController.ErrorResponse("Internal server error")
            );
        }
    }

    /**
     * Get today's sales
     * GET /api/dashboard/today
     * Security: JWT required
     */
    @GetMapping("/today")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getTodaysSales() {
        try {
            LocalDateTime startOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
            LocalDateTime endOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

            List<SalesResponse> sales = salesService.getSalesByDateRange(startOfDay, endOfDay);

            return ResponseEntity.ok(new DashboardController.SuccessResponse(
                "Today's sales retrieved successfully",
                sales
            ));

        } catch (Exception e) {
            logger.severe("Error retrieving today's sales: " + e.getMessage());
            return ResponseEntity.status(500).body(
                new DashboardController.ErrorResponse("Internal server error")
            );
        }
    }

    /**
     * Get sales for date range
     * GET /api/dashboard/range?startDate=2024-01-01&endDate=2024-01-31
     * Security: JWT required
     */
    @GetMapping("/range")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getSalesByDateRange(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        try {
            LocalDateTime start = LocalDateTime.of(LocalDate.parse(startDate), LocalTime.MIN);
            LocalDateTime end = LocalDateTime.of(LocalDate.parse(endDate), LocalTime.MAX);

            List<SalesResponse> sales = salesService.getSalesByDateRange(start, end);

            return ResponseEntity.ok(new DashboardController.SuccessResponse(
                "Sales for date range retrieved successfully",
                sales
            ));

        } catch (java.time.format.DateTimeParseException e) {
            return ResponseEntity.badRequest().body(
                new DashboardController.ErrorResponse("Invalid date format. Use YYYY-MM-DD")
            );
        } catch (Exception e) {
            logger.severe("Error retrieving sales by date range: " + e.getMessage());
            return ResponseEntity.status(500).body(
                new DashboardController.ErrorResponse("Internal server error")
            );
        }
    }

    /**
     * Get live sales (since timestamp)
     * GET /api/dashboard/live?since=2024-01-21T10:30:00
     * Security: JWT required
     */
    @GetMapping("/live")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getLiveSales(
            @RequestParam(required = false) String since) {
        try {
            List<SalesResponse> sales;

            if (since != null && !since.isEmpty()) {
                LocalDateTime sinceTime = LocalDateTime.parse(since);
                sales = salesService.getSalesSince(sinceTime);
            } else {
                // Default: last 1 hour
                LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
                sales = salesService.getSalesSince(oneHourAgo);
            }

            return ResponseEntity.ok(new DashboardController.SuccessResponse(
                "Live sales retrieved successfully",
                sales
            ));

        } catch (Exception e) {
            logger.severe("Error retrieving live sales: " + e.getMessage());
            return ResponseEntity.status(500).body(
                new DashboardController.ErrorResponse("Internal server error")
            );
        }
    }

    /**
     * Get sales by till ID with date range
     * GET /api/dashboard/till/{tillId}?startDate=2024-01-01&endDate=2024-01-31
     * Security: JWT required
     */
    @GetMapping("/till/{tillId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getSalesByTillAndDateRange(
            @PathVariable String tillId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            List<SalesResponse> sales;

            if (startDate != null && endDate != null) {
                LocalDateTime start = LocalDateTime.of(LocalDate.parse(startDate), LocalTime.MIN);
                LocalDateTime end = LocalDateTime.of(LocalDate.parse(endDate), LocalTime.MAX);
                sales = salesService.getSalesByTillAndDateRange(tillId, start, end);
            } else {
                sales = salesService.getSalesByTill(tillId);
            }

            return ResponseEntity.ok(new DashboardController.SuccessResponse(
                "Sales for till " + tillId + " retrieved successfully",
                sales
            ));

        } catch (Exception e) {
            logger.severe("Error retrieving sales by till: " + e.getMessage());
            return ResponseEntity.status(500).body(
                new DashboardController.ErrorResponse("Internal server error")
            );
        }
    }

    /**
     * Get sales statistics
     * GET /api/dashboard/stats
     * Security: JWT required
     */
    @GetMapping("/stats")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getSalesStatistics(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            List<SalesResponse> sales;

            if (startDate != null && endDate != null) {
                LocalDateTime start = LocalDateTime.of(LocalDate.parse(startDate), LocalTime.MIN);
                LocalDateTime end = LocalDateTime.of(LocalDate.parse(endDate), LocalTime.MAX);
                sales = salesService.getSalesByDateRange(start, end);
            } else {
                LocalDateTime startOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
                LocalDateTime endOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
                sales = salesService.getSalesByDateRange(startOfDay, endOfDay);
            }

            // Build statistics
            double totalAmount = sales.stream()
                    .mapToDouble(s -> s.getTotalAmount().doubleValue())
                    .sum();

            int totalItems = sales.stream()
                    .mapToInt(SalesResponse::getItemsCount)
                    .sum();

            Map<String, Long> paymentMethodStats = new HashMap<>();
            Map<String, Double> paymentMethodAmount = new HashMap<>();

            sales.forEach(sale -> {
                paymentMethodStats.merge(sale.getPaymentMethod(), 1L, Long::sum);
                paymentMethodAmount.merge(sale.getPaymentMethod(),
                    sale.getTotalAmount().doubleValue(), Double::sum);
            });

            Map<String, Object> stats = new HashMap<>();
            stats.put("totalTransactions", sales.size());
            stats.put("totalAmount", totalAmount);
            stats.put("totalItems", totalItems);
            stats.put("averageTransaction", sales.size() > 0 ? totalAmount / sales.size() : 0);
            stats.put("paymentMethods", paymentMethodStats);
            stats.put("paymentMethodAmounts", paymentMethodAmount);

            return ResponseEntity.ok(new DashboardController.SuccessResponse(
                "Sales statistics retrieved successfully",
                stats
            ));

        } catch (Exception e) {
            logger.severe("Error retrieving sales statistics: " + e.getMessage());
            return ResponseEntity.status(500).body(
                new DashboardController.ErrorResponse("Internal server error")
            );
        }
    }

    /**
     * Health check
     * GET /api/dashboard/health
     */
    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(new DashboardController.SuccessResponse("Dashboard API is healthy", "OK"));
    }

    // Inner classes for responses
    public static class ErrorResponse {
        private String status;
        private String message;

        public ErrorResponse(String message) {
            this.status = "ERROR";
            this.message = message;
        }

        public String getStatus() {
            return status;
        }

        public String getMessage() {
            return message;
        }
    }

    public static class SuccessResponse {
        private String status;
        private String message;
        private Object data;

        public SuccessResponse(String message, Object data) {
            this.status = "SUCCESS";
            this.message = message;
            this.data = data;
        }

        public String getStatus() {
            return status;
        }

        public String getMessage() {
            return message;
        }

        public Object getData() {
            return data;
        }
    }
}
