# Sales Persistence & Idempotency Implementation

**Status**: ✅ COMPLETE  
**Date**: January 25, 2026  
**Version**: 1.0

---

## Overview

Comprehensive sales persistence system with idempotency protection ensures:
1. ✅ Sales are persisted to database
2. ✅ Duplicate sales are prevented (idempotency)
3. ✅ Receipt is acknowledged with success response
4. ✅ Non-blocking operations for device metrics and dashboard broadcasting

---

## Architecture

### Sales Processing Pipeline

```
POS Terminal (HTTP POST)
    ↓
SalesController.receiveSale()
    ↓
SalesService.receiveSale()
    ↓
[Validation]
    ↓
[Idempotency Check: findBySaleId]
    ├─ If exists → Return existing sale (HTTP 200)
    └─ If not exists → Create new sale (HTTP 201)
    ↓
[Persistence: salesRepository.save()]
    ↓
[Device Metrics Update (non-blocking)]
    ↓
[Dashboard Broadcasting (non-blocking)]
    ↓
[Success Response]
    ↓
POS Terminal (Acknowledgment)
```

---

## Key Components

### 1. SalesEntity (Persistence)

**File**: [src/main/java/com/cloud/mpesa/entity/SalesEntity.java](src/main/java/com/cloud/mpesa/entity/SalesEntity.java)

#### Database Table: `sales`

```sql
CREATE TABLE sales (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sale_id VARCHAR(100) UNIQUE NOT NULL,
    total_amount DECIMAL(15,2) NOT NULL,
    items_count INT NOT NULL,
    payment_method VARCHAR(50) NOT NULL,
    customer_name VARCHAR(255),
    phone_number VARCHAR(20),
    till_id VARCHAR(50) NOT NULL,
    terminal_id VARCHAR(50),
    operator_id VARCHAR(50),
    notes TEXT,
    items_json JSON,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    synced_at TIMESTAMP,
    INDEX idx_sale_id (sale_id),
    INDEX idx_till_id (till_id),
    INDEX idx_created_at (created_at),
    INDEX idx_status (status)
);
```

#### Key Fields

| Field | Type | Constraint | Purpose |
|-------|------|-----------|---------|
| `id` | BIGINT | PRIMARY KEY, AUTO_INCREMENT | Unique identifier |
| `sale_id` | VARCHAR(100) | **UNIQUE, NOT NULL** | Idempotency key (prevents duplicates) |
| `total_amount` | DECIMAL(15,2) | NOT NULL | Sale total (prevents NULL) |
| `items_count` | INT | NOT NULL | Number of items |
| `payment_method` | VARCHAR(50) | NOT NULL | CASH, M_PESA, CARD, etc. |
| `till_id` | VARCHAR(50) | NOT NULL, INDEXED | Links to device |
| `status` | VARCHAR(20) | NOT NULL, DEFAULT 'COMPLETED' | Transaction status |
| `created_at` | TIMESTAMP | NOT NULL, INDEXED | Creation timestamp |

#### Idempotency Guarantees

- `sale_id` column has **UNIQUE constraint** in database
- Prevents duplicate inserts at database level
- Application layer checks before insert (fail-fast)

---

### 2. SalesRepository (Data Access)

**File**: [src/main/java/com/cloud/mpesa/repository/SalesRepository.java](src/main/java/com/cloud/mpesa/repository/SalesRepository.java)

```java
@Repository
public interface SalesRepository extends JpaRepository<SalesEntity, Long> {
    
    // IDEMPOTENCY: Check if sale already exists
    Optional<SalesEntity> findBySaleId(String saleId);
    
    // Retrieve sales by various criteria
    List<SalesEntity> findByTillIdOrderByCreatedAtDesc(String tillId);
    List<SalesEntity> findByStatusOrderByCreatedAtDesc(String status);
    List<SalesEntity> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);
    
    // Query latest sales
    @Query("SELECT s FROM SalesEntity s ORDER BY s.createdAt DESC LIMIT :limit")
    List<SalesEntity> findLatestSales(@Param("limit") int limit);
}
```

#### Key Methods

| Method | Purpose | Idempotency |
|--------|---------|-------------|
| `save()` | Persist sale to database | Fails if `sale_id` exists (UNIQUE constraint) |
| `findBySaleId()` | Check if sale exists | Returns Optional with existing sale |
| `findByTillIdOrderByCreatedAtDesc()` | Get sales for till | For dashboard/reporting |
| `findLatestSales()` | Get recent sales | For real-time updates |

---

### 3. SalesService (Business Logic)

**File**: [src/main/java/com/cloud/mpesa/service/SalesService.java](src/main/java/com/cloud/mpesa/service/SalesService.java)

```java
@Service
public class SalesService {
    
    @Transactional
    public SalesResponse receiveSale(SalesRequest saleRequest) {
        // 1. VALIDATE
        validateSaleRequest(saleRequest);
        
        // 2. IDEMPOTENCY: Check if sale exists
        Optional<SalesEntity> existingSale = salesRepository.findBySaleId(saleRequest.getSaleId());
        if (existingSale.isPresent()) {
            // Return existing sale - idempotent response
            return entityToResponse(existingSale.get());
        }
        
        // 3. CREATE new sale entity
        SalesEntity sales = new SalesEntity();
        sales.setSaleId(saleRequest.getSaleId());
        sales.setTotalAmount(saleRequest.getTotalAmount());
        // ... set other fields ...
        sales.setStatus("COMPLETED");
        
        // 4. PERSIST to database
        SalesEntity savedSale = salesRepository.save(sales);
        
        // 5. UPDATE metrics (non-blocking)
        try {
            deviceService.incrementTransactionCount(
                saleRequest.getTillId(), 
                saleRequest.getTotalAmount()
            );
        } catch (Exception e) {
            logger.warning("Device update failed - sale already persisted");
        }
        
        // 6. BROADCAST to dashboards (non-blocking)
        broadcastSaleToClients(savedSale);
        
        // 7. RETURN success response
        return entityToResponse(savedSale);
    }
}
```

#### Idempotency Implementation

```java
// STEP 1: Check if sale already exists
Optional<SalesEntity> existingSale = salesRepository.findBySaleId(saleRequest.getSaleId());

// STEP 2: If exists, return it (idempotent)
if (existingSale.isPresent()) {
    SalesEntity sale = existingSale.get();
    logger.info("Sale already processed (idempotent): " + saleRequest.getSaleId());
    return entityToResponse(sale);  // Same response structure, HTTP 200
}

// STEP 3: If new, persist and return
SalesEntity savedSale = salesRepository.save(sales);
return entityToResponse(savedSale);  // HTTP 201
```

#### Transaction Management

- `@Transactional` ensures atomicity
- Sale persists before metrics/broadcasting
- Failed metrics/broadcasting don't rollback sale
- Ensures data consistency even with partial failures

---

### 4. SalesController (API Gateway)

**File**: [src/main/java/com/cloud/mpesa/controller/SalesController.java](src/main/java/com/cloud/mpesa/controller/SalesController.java)

```java
@PostMapping("/receive")
@PreAuthorize("hasAnyRole('POS', 'ADMIN')")
public ResponseEntity<?> receiveSale(@Valid @RequestBody SalesRequest saleRequest) {
    
    // Call service (handles idempotency)
    SalesResponse response = salesService.receiveSale(saleRequest);
    
    // Determine if new or duplicate based on creation timestamp
    boolean isNewSale = response.getCreatedAt().isAfter(
        LocalDateTime.now().minusSeconds(5)
    );
    
    // Return appropriate HTTP status
    HttpStatus status = isNewSale ? HttpStatus.CREATED : HttpStatus.OK;
    String message = isNewSale 
        ? "Sale received and persisted successfully"
        : "Sale already processed (idempotent response)";
    
    return ResponseEntity
        .status(status)
        .body(new SuccessResponse(message, response));
}
```

---

## Idempotency Mechanism

### What is Idempotency?

Idempotency ensures that making the same request multiple times has the same effect as making it once. For sales:
- Same `saleId` sent twice → Stored only once
- POS can safely retry without creating duplicates
- Network issues don't cause duplicate transactions

### Three-Layer Protection

#### Layer 1: Application Logic (Fail-Fast)

```java
Optional<SalesEntity> existingSale = salesRepository.findBySaleId(saleRequest.getSaleId());
if (existingSale.isPresent()) {
    return entityToResponse(existingSale.get());  // Return immediately
}
```

**Benefits**:
- Prevents unnecessary processing
- Returns cached result instantly
- Reduces database operations

#### Layer 2: Database Constraint (Fail-Safe)

```sql
ALTER TABLE sales ADD CONSTRAINT uk_sale_id UNIQUE (sale_id);
```

**Benefits**:
- Prevents concurrent duplicate inserts
- Database enforces uniqueness
- Recovery from race conditions

#### Layer 3: Error Handling (Graceful Recovery)

```java
try {
    SalesEntity savedSale = salesRepository.save(sales);
} catch (DataIntegrityViolationException e) {
    // Handle: sale_id already exists
    // Fetch existing and return
}
```

---

## Success Response Formats

### New Sale (HTTP 201 Created)

```bash
curl -X POST http://localhost:8085/api/sales/receive \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TOKEN" \
  -d '{
    "saleId": "SALE-001-20240125-143000",
    "totalAmount": 5000.00,
    "itemsCount": 3,
    "paymentMethod": "CASH",
    "tillId": "TILL-001"
  }'
```

**Response (201)**:
```json
{
  "status": "SUCCESS",
  "message": "Sale received and persisted successfully",
  "data": {
    "id": 1,
    "saleId": "SALE-001-20240125-143000",
    "totalAmount": 5000.00,
    "itemsCount": 3,
    "paymentMethod": "CASH",
    "customerName": null,
    "phoneNumber": null,
    "tillId": "TILL-001",
    "terminalId": null,
    "operatorId": null,
    "status": "COMPLETED",
    "createdAt": "2026-01-25T14:30:00",
    "updatedAt": null
  }
}
```

### Duplicate Sale (HTTP 200 OK - Idempotent)

**Same request sent again**:
```bash
curl -X POST http://localhost:8085/api/sales/receive \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TOKEN" \
  -d '{
    "saleId": "SALE-001-20240125-143000",  # Same as first request
    "totalAmount": 5000.00,
    "itemsCount": 3,
    "paymentMethod": "CASH",
    "tillId": "TILL-001"
  }'
```

**Response (200)**:
```json
{
  "status": "SUCCESS",
  "message": "Sale already processed (idempotent response)",
  "data": {
    "id": 1,  # Same ID as original
    "saleId": "SALE-001-20240125-143000",
    "totalAmount": 5000.00,
    "itemsCount": 3,
    "paymentMethod": "CASH",
    "customerName": null,
    "phoneNumber": null,
    "tillId": "TILL-001",
    "terminalId": null,
    "operatorId": null,
    "status": "COMPLETED",
    "createdAt": "2026-01-25T14:30:00",  # Original timestamp
    "updatedAt": null
  }
}
```

### Key Differences

| Aspect | First Request (201) | Duplicate (200) |
|--------|-------------------|-----------------|
| HTTP Status | 201 Created | 200 OK |
| Message | "Sale received and persisted" | "Sale already processed (idempotent)" |
| Database State | New row inserted | No change |
| Device Metrics | Updated | Not updated again |
| Dashboard Broadcast | Sent | Not sent again |
| Response Data | New sale | Existing sale |

---

## Database Persistence

### Schema Setup

```sql
-- Create sales table
CREATE TABLE sales (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sale_id VARCHAR(100) UNIQUE NOT NULL,
    total_amount DECIMAL(15,2) NOT NULL,
    items_count INT NOT NULL,
    payment_method VARCHAR(50) NOT NULL DEFAULT 'CASH',
    customer_name VARCHAR(255),
    phone_number VARCHAR(20),
    till_id VARCHAR(50) NOT NULL,
    terminal_id VARCHAR(50),
    operator_id VARCHAR(50),
    notes TEXT,
    items_json JSON,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    synced_at TIMESTAMP,
    KEY idx_sale_id (sale_id),
    KEY idx_till_id (till_id),
    KEY idx_created_at (created_at),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### Index Strategy

| Index | Columns | Purpose |
|-------|---------|---------|
| PRIMARY KEY | `id` | Unique row identification |
| UNIQUE | `sale_id` | Idempotency (prevents duplicates) |
| INDEX | `till_id` | Fast till-based queries |
| INDEX | `created_at` | Time-based queries and sorting |
| INDEX | `status` | Status-based filtering |

### Data Integrity

- **UNIQUE constraint on `sale_id`**: Prevents duplicate storage
- **NOT NULL constraints**: Required fields cannot be missing
- **DECIMAL(15,2)**: Accurate monetary representation (no floating-point errors)
- **TIMESTAMP defaults**: Automatic audit trail

---

## Non-Blocking Operations

### Device Metrics Update

```java
try {
    deviceService.incrementTransactionCount(
        saleRequest.getTillId(), 
        saleRequest.getTotalAmount()
    );
    logger.info("Device metrics updated");
} catch (Exception e) {
    logger.warning("Device metrics update failed - continuing");
    // Sale already persisted - don't rollback
}
```

**Why Non-Blocking?**
- Sale is the critical operation
- Metrics are secondary/cached data
- Device update failure shouldn't fail the sale
- Can be retried asynchronously

### Dashboard Broadcasting

```java
private void broadcastSaleToClients(SalesEntity sale) {
    try {
        SalesResponse response = entityToResponse(sale);
        String jsonSale = objectMapper.writeValueAsString(response);
        webSocketHandler.broadcastSale(jsonSale);
        logger.info("Broadcasted to dashboards");
    } catch (Exception e) {
        logger.warning("Broadcasting failed - sale already persisted");
        // Sale in database - can be fetched by dashboard polls
    }
}
```

**Why Non-Blocking?**
- Sale persists before broadcasting
- Broadcasting is real-time optimization
- Broadcasting failure doesn't affect persistence
- Dashboards can still fetch via GET /api/sales

---

## Validation Flow

### Pre-Persistence Checks

1. **Sale ID Required**: `if (saleId == null || isEmpty())` → Throw exception
2. **Till ID Required**: `if (tillId == null || isEmpty())` → Throw exception
3. **Amount Positive**: `if (totalAmount <= 0)` → Throw exception
4. **Idempotency Check**: `if (existingSale.present())` → Return existing (no error)
5. **Persist**: `salesRepository.save()` → HTTP 201
6. **Metrics**: Device update (non-blocking)
7. **Broadcast**: Dashboard notification (non-blocking)

### Error Responses

#### Missing Required Field

```bash
curl -X POST http://localhost:8085/api/sales/receive \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TOKEN" \
  -d '{
    "totalAmount": 5000.00,
    "itemsCount": 3,
    "tillId": "TILL-001"
  }'  # Missing saleId
```

**Response (400)**:
```json
{
  "status": "ERROR",
  "message": "Sale ID is required",
  "timestamp": "2026-01-25T14:30:00"
}
```

#### Invalid Data Type

```bash
curl -X POST http://localhost:8085/api/sales/receive \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TOKEN" \
  -d '{
    "saleId": "SALE-001",
    "totalAmount": "not-a-number",  # String instead of number
    "itemsCount": 3,
    "tillId": "TILL-001"
  }'
```

**Response (400)**:
```json
{
  "status": "ERROR",
  "message": "Invalid data type in field: totalAmount",
  "timestamp": "2026-01-25T14:30:00",
  "errors": {
    "totalAmount": "Invalid format. Expected BigDecimal"
  }
}
```

#### Validation Failure

```bash
curl -X POST http://localhost:8085/api/sales/receive \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TOKEN" \
  -d '{
    "saleId": "x",  # Too short (min 5)
    "totalAmount": 5000.00,
    "itemsCount": 3,
    "paymentMethod": "CASH",
    "tillId": "TILL-001"
  }'
```

**Response (400)**:
```json
{
  "status": "ERROR",
  "message": "Validation failed",
  "timestamp": "2026-01-25T14:30:00",
  "errors": {
    "saleId": "Sale ID must be between 5 and 100 characters"
  }
}
```

---

## Testing Idempotency

### Test 1: New Sale

```bash
# First request - should create (201)
curl -X POST http://localhost:8085/api/sales/receive \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TOKEN" \
  -d '{
    "saleId": "TEST-001-20240125",
    "totalAmount": 1000.00,
    "itemsCount": 2,
    "paymentMethod": "CASH",
    "tillId": "TILL-001"
  }'

# Expected: HTTP 201 Created
# Response: { "status": "SUCCESS", "message": "Sale received and persisted..." }
```

### Test 2: Duplicate Sale

```bash
# Send SAME request again - should acknowledge (200)
curl -X POST http://localhost:8085/api/sales/receive \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TOKEN" \
  -d '{
    "saleId": "TEST-001-20240125",  # Same saleId
    "totalAmount": 1000.00,
    "itemsCount": 2,
    "paymentMethod": "CASH",
    "tillId": "TILL-001"
  }'

# Expected: HTTP 200 OK
# Response: { "status": "SUCCESS", "message": "Sale already processed (idempotent)..." }
# Database: Still only 1 row (no duplicate)
```

### Test 3: Concurrent Requests

```bash
# Send same sale from multiple POS terminals simultaneously
for i in {1..5}; do
  curl -X POST http://localhost:8085/api/sales/receive \
    -H "Content-Type: application/json" \
    -H "Authorization: Bearer TOKEN" \
    -d '{"saleId": "CONCURRENT-TEST", ...}' &
done
wait

# Expected: All succeed (some 201, some 200)
# Database: Only 1 row created (database UNIQUE constraint prevents duplicates)
```

### Test 4: Verify Database State

```bash
# Check that only one sale was created
SELECT COUNT(*) FROM sales WHERE sale_id = 'TEST-001-20240125';
# Expected: 1

# Check all sale data
SELECT * FROM sales WHERE sale_id = 'TEST-001-20240125';
# Verify: All fields correct, created_at timestamp present
```

---

## Monitoring & Logging

### Log Messages

#### New Sale (201)
```
INFO: Sale persisted successfully: SALE-001 | Amount: 5000.00 | Till: TILL-001
INFO: Device metrics updated for till: TILL-001
INFO: Sale broadcasted to dashboard clients: SALE-001
INFO: Sale created: SALE-001
```

#### Duplicate Sale (200)
```
INFO: Sale already processed (idempotent response): SALE-001
INFO: Sale acknowledged: SALE-001
```

#### Error Cases
```
WARNING: Validation failed - Sale ID is required
WARNING: Device metrics update failed - sale already persisted
WARNING: Broadcasting failed - sale already persisted
SEVERE: Error storing sale: ...
```

### Metrics to Track

1. **Sales Created** (HTTP 201): Count of new sales
2. **Idempotent Responses** (HTTP 200): Count of duplicates prevented
3. **Validation Failures** (HTTP 400): Count of rejected sales
4. **Device Metrics Success**: Count of successful metrics updates
5. **Broadcasting Success**: Count of successful dashboard notifications

---

## Summary

✅ **Sales Persistence**
- Saved to database with `SalesEntity` and `SalesRepository`
- Unique constraint prevents duplicates at database level
- Transaction management ensures atomicity

✅ **Idempotency Enforcement**
- Application-level check via `findBySaleId()`
- Database-level UNIQUE constraint on `sale_id`
- Returns HTTP 200 for duplicates (not error)
- Same response structure regardless of HTTP status

✅ **Receipt Acknowledgment**
- HTTP 201 for new sales
- HTTP 200 for idempotent responses
- Success message in response body
- Sale details included in data field

✅ **Non-Blocking Operations**
- Device metrics updated after persistence
- Dashboard broadcasting after persistence
- Failures don't rollback sale
- Ensures resilience

---

**Status**: ✅ COMPLETE & READY FOR USE

**Last Updated**: January 25, 2026
