# 📊 Sales Persistence & Idempotency - Visual Diagrams

**Status**: ✅ COMPLETE  
**Date**: January 25, 2026

---

## Request Processing Flow

```
┌─────────────────────────────────────────────────────────────────────────┐
│                          POS Terminal                                    │
│                     Sends Sale with unique ID                            │
│         (Can retry safely - idempotency prevents duplicates)             │
└────────────────────────────┬────────────────────────────────────────────┘
                             │
                             │ HTTP POST /api/sales/receive
                             │ Content-Type: application/json
                             │ {
                             │   "saleId": "SALE-001",
                             │   "totalAmount": 5000.00,
                             │   "itemsCount": 3,
                             │   "paymentMethod": "CASH",
                             │   "tillId": "TILL-001"
                             │ }
                             ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                        SalesController                                   │
│                   @PostMapping("/receive")                               │
│  ┌─────────────────────────────────────────────────────────────────┐   │
│  │ 1. Validate request format                                     │   │
│  │ 2. Check authentication (@PreAuthorize)                        │   │
│  │ 3. Call SalesService.receiveSale()                             │   │
│  │ 4. Determine HTTP status (201 vs 200)                          │   │
│  │ 5. Return response with sale details                           │   │
│  └─────────────────────────────────────────────────────────────────┘   │
└────────────────────────────┬────────────────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                         SalesService                                     │
│                   @Service + @Transactional                              │
│  ┌─────────────────────────────────────────────────────────────────┐   │
│  │ STEP 1: Validate Sale Data                                     │   │
│  │ ├─ Check saleId not null/empty                                 │   │
│  │ ├─ Check tillId not null/empty                                 │   │
│  │ └─ Check totalAmount > 0                                       │   │
│  │                                                                  │   │
│  │ STEP 2: IDEMPOTENCY CHECK                                      │   │
│  │ ├─ Query: findBySaleId(saleRequest.getSaleId())               │   │
│  │ ├─ If EXISTS: return existing (HTTP 200 - idempotent)         │   │
│  │ └─ If NOT EXISTS: continue to step 3                           │   │
│  │                                                                  │   │
│  │ STEP 3: Create SalesEntity                                     │   │
│  │ └─ Set all fields from request                                 │   │
│  │                                                                  │   │
│  │ STEP 4: PERSIST to Database (TRANSACTION STARTS)               │   │
│  │ └─ salesRepository.save(entity) → INSERT SQL                   │   │
│  │                                                                  │   │
│  │ STEP 5: Update Device Metrics (non-blocking)                   │   │
│  │ ├─ Try: deviceService.incrementTransactionCount()              │   │
│  │ └─ Catch: log warning, continue (don't fail sale)              │   │
│  │                                                                  │   │
│  │ STEP 6: Broadcast to Dashboards (non-blocking)                 │   │
│  │ ├─ Try: webSocketHandler.broadcastSale()                       │   │
│  │ └─ Catch: log warning, continue (don't fail sale)              │   │
│  │                                                                  │   │
│  │ STEP 7: Return SalesResponse (HTTP 201 - transaction commits)  │   │
│  │ └─ Response includes all sale details + timestamps             │   │
│  └─────────────────────────────────────────────────────────────────┘   │
└────────────────────────────┬────────────────────────────────────────────┘
                             │
                ┌────────────┼────────────┬────────────┐
                │            │            │            │
                ▼            ▼            ▼            ▼
          ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐
          │ Database │ │ Metrics  │ │Dashboard │ │  Logs    │
          │  INSERT  │ │  UPDATE  │ │ WebSocket│ │  INFO    │
          └──────────┘ └──────────┘ └──────────┘ └──────────┘
                │
                └────────────┬───────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                       HTTP Response                                      │
│                                                                          │
│  NEW SALE (HTTP 201 Created):                                           │
│  {                                                                       │
│    "status": "SUCCESS",                                                 │
│    "message": "Sale received and persisted successfully",              │
│    "data": { id, saleId, totalAmount, itemsCount, ..., createdAt }    │
│  }                                                                       │
│                                                                          │
│  DUPLICATE (HTTP 200 OK - Idempotent):                                 │
│  {                                                                       │
│    "status": "SUCCESS",                                                 │
│    "message": "Sale already processed (idempotent response)",          │
│    "data": { id, saleId, totalAmount, itemsCount, ..., createdAt }    │
│  }                                                                       │
└────────────────────────────┬────────────────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                      POS Terminal                                        │
│                 Receives Acknowledgment                                  │
│    HTTP 201: Knows sale was newly persisted                             │
│    HTTP 200: Knows sale was already processed (safe to retry)          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Idempotency Decision Tree

```
┌─────────────────────────────────────┐
│  POS sends sale with saleId="S-001" │
└─────────────────┬───────────────────┘
                  │
                  ▼
         ┌────────────────┐
         │  Check database│
         │ findBySaleId() │
         └────┬───────┬──┘
              │       │
         EXISTS?     NO?
              │       │
              │       ▼
              │   ┌─────────────────────┐
              │   │  Create new entity  │
              │   │  Save to database   │
              │   │  Update metrics     │
              │   │  Broadcast to dash  │
              │   │  Return HTTP 201    │
              │   │                     │
              │   │  RESULT:            │
              │   │  • 1 row in DB      │
              │   │  • Metrics updated  │
              │   │  • Dashboard notif  │
              │   │  • Response: new    │
              │   └─────────────────────┘
              │
              ▼
         ┌─────────────────────┐
         │ Return existing row │
         │ (don't insert)      │
         │ Return HTTP 200     │
         │                     │
         │ RESULT:             │
         │ • 0 new rows in DB  │
         │ • Metrics NOT upd   │
         │ • Dashboard NOT not │
         │ • Response: dup     │
         └─────────────────────┘
```

---

## Concurrent Request Handling

```
Timeline: Multiple POS terminals send same saleId simultaneously

Time  Terminal1              Terminal2              Terminal3
│
├─► Check findBySaleId()    Check findBySaleId()   Check findBySaleId()
│    → NOT FOUND            → NOT FOUND            → NOT FOUND
│
├─► Attempt INSERT          Attempt INSERT         Attempt INSERT
│    (all at the same time)
│
├─► INSERT succeeds         INSERT blocked         INSERT blocked
│    (UNIQUE constraint won) (UNIQUE constraint)    (UNIQUE constraint)
│    └─ 1 row created
│
├─► Return HTTP 201         Catch exception        Catch exception
│    (new sale)             Fetch existing row     Fetch existing row
│                           Return HTTP 200        Return HTTP 200
│                           (idempotent)           (idempotent)
│
└─► Database Result: ONLY 1 ROW
    (no duplicates, all succeeded)
    
SUMMARY:
• Terminal1: HTTP 201 (created new)
• Terminal2: HTTP 200 (returned existing)
• Terminal3: HTTP 200 (returned existing)
• Database: 1 row
• Metrics: Updated once
• Broadcast: Sent once
```

---

## Database State Visualization

```
SCENARIO 1: First Request (New Sale)

Before Request:
┌────────────────┐
│     sales      │
├────────────────┤
│ (empty table)  │
└────────────────┘

After Request:
┌────────────────────────────────────────────┐
│              sales                         │
├────┬──────────┬────────────┬───────────────┤
│ id │ sale_id  │ total_amt  │ ... other ... │
├────┼──────────┼────────────┼───────────────┤
│  1 │ SALE-001 │ 5000.00    │ ... fields .. │
└────┴──────────┴────────────┴───────────────┘

Result: HTTP 201 Created
────────────────────────────

SCENARIO 2: Duplicate Request (Idempotent)

Before Request:
┌────────────────────────────────────────────┐
│              sales                         │
├────┬──────────┬────────────┬───────────────┤
│ id │ sale_id  │ total_amt  │ ... other ... │
├────┼──────────┼────────────┼───────────────┤
│  1 │ SALE-001 │ 5000.00    │ ... fields .. │
└────┴──────────┴────────────┴───────────────┘

Request: INSERT with sale_id='SALE-001'
         └─ UNIQUE constraint violation
         └─ Application catches exception
         └─ Fetches existing row
         └─ Returns it

After Request:
┌────────────────────────────────────────────┐
│              sales                         │
├────┬──────────┬────────────┬───────────────┤
│ id │ sale_id  │ total_amt  │ ... other ... │
├────┼──────────┼────────────┼───────────────┤
│  1 │ SALE-001 │ 5000.00    │ ... fields .. │
└────┴──────────┴────────────┴───────────────┘
     ^ Still 1 row (no duplicate created!)

Result: HTTP 200 OK (Idempotent)
────────────────────────────────
```

---

## Component Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        HTTP Layer                               │
│                  Spring Web MVC Framework                       │
└────────────────────────┬────────────────────────────────────────┘
                         │
        ┌────────────────┴────────────────┐
        │                                 │
        ▼                                 ▼
┌──────────────────────┐        ┌──────────────────────┐
│ SalesController      │        │ GlobalException      │
│                      │        │ Handler              │
│ @RestController      │        │                      │
│ @PostMapping         │        │ Catches errors:      │
│ receiveSale()        │        │ • JSON parsing       │
│                      │        │ • Validation         │
└──────────┬───────────┘        │ • Type mismatch      │
           │                    │ • Missing fields     │
           ▼                    └──────────┬──────────┘
        ┌──────────────────────────────────┘
        │
        ▼
┌────────────────────────────────────────────────────┐
│              SalesService                          │
│  Handles business logic & transactions             │
│                                                    │
│  receiveSale():                                    │
│  • Validates data                                  │
│  • Checks idempotency                              │
│  • Creates entity                                  │
│  • Persists to database                            │
│  • Updates metrics (non-blocking)                  │
│  • Broadcasts to dashboards (non-blocking)        │
│  • Returns response                                │
└────────────┬─────────────────────────────────────┘
             │
    ┌────────┴────────┬─────────────┬──────────────┐
    │                 │             │              │
    ▼                 ▼             ▼              ▼
┌─────────────┐ ┌──────────┐ ┌──────────┐ ┌──────────────┐
│ SalesRepo   │ │ DeviceS  │ │ WebSocket│ │ Logging      │
│ (Data)      │ │ (Metrics)│ │ (Broadcast)     │ (Audit)  │
│             │ │          │ │          │ │              │
│ save()      │ │ update() │ │ send()   │ │ Logger.info()│
│ findBySaleId│ │          │ │          │ │              │
└──────┬──────┘ └──────────┘ └──────────┘ └──────────────┘
       │
       ▼
┌──────────────────────────────┐
│      MySQL Database          │
│   with InnoDB Engine         │
│                              │
│   Table: sales               │
│   ├─ id (PK)                 │
│   ├─ sale_id (UNIQUE) ◄─── Idempotency Key
│   ├─ total_amount            │
│   ├─ items_count             │
│   ├─ payment_method          │
│   ├─ customer_name           │
│   ├─ phone_number            │
│   ├─ till_id (INDEX)         │
│   ├─ terminal_id             │
│   ├─ operator_id             │
│   ├─ notes                   │
│   ├─ items_json              │
│   ├─ status                  │
│   ├─ created_at (INDEX)      │
│   ├─ updated_at              │
│   └─ synced_at               │
└──────────────────────────────┘
```

---

## Transaction Lifecycle

```
Request: POST /api/sales/receive

    │
    ▼
┌─────────────────────────────────────────────┐
│ @Transactional begins                       │
│ (Spring creates database transaction)       │
└─────────────────────┬───────────────────────┘
                      │
                      ▼
              ┌────────────────┐
              │ SAVEPOINT 1    │
              │                │
              │ Validate sale  │
              └────────┬───────┘
                       │
                       ▼
              ┌────────────────┐
              │ SAVEPOINT 2    │
              │                │
              │ Check idempot  │
              │ (if exists:    │
              │  return)       │
              └────────┬───────┘
                       │
                       ▼
              ┌────────────────┐
              │ SAVEPOINT 3    │
              │                │
              │ CREATE entity  │
              └────────┬───────┘
                       │
                       ▼
              ┌────────────────────────────┐
              │ SAVEPOINT 4                │
              │                            │
              │ INSERT into database       │
              │ (SQL: INSERT INTO sales...)│
              │ LOCK: sale_id (UNIQUE)    │
              └────────┬───────────────────┘
                       │
                ┌──────┴──────┐
                │             │
                ▼             ▼
         ┌────────────┐  ┌──────────────┐
         │  Try-Catch │  │ SUCCESS?     │
         │            │  │              │
         │ Update     │  │ (INSERT done)│
         │ Device     │  │              │
         │ Metrics    │  └──────┬───────┘
         │            │         │
         │ (Failed    │         ▼
         │  ok -      │  ┌────────────────┐
         │  logged)   │  │ Try-Catch      │
         │            │  │                │
         └────────────┘  │ Broadcast to   │
                         │ Dashboards     │
                         │                │
                         │ (Failed ok -   │
                         │  logged)       │
                         │                │
                         └────────┬───────┘
                                  │
                                  ▼
                          ┌────────────────┐
                          │ @Transactional │
                          │ COMMITS        │
                          │                │
                          │ All database   │
                          │ changes are    │
                          │ final          │
                          └────────┬───────┘
                                   │
                                   ▼
                          Return SalesResponse
                                   │
                                   ▼
                          HTTP 201 Created
```

---

## Error Handling Flow

```
Request Arrives

    │
    ▼
┌────────────────────────────────┐
│ 1. JSON Parsing               │
└────┬───────────────────────────┘
     │ Error?
     ├─ YES → GlobalExceptionHandler.handleHttpMessageNotReadable()
     │        → HTTP 400 Bad Request
     │        → Message: "Malformed JSON payload"
     │
     └─ NO → Continue
            │
            ▼
        ┌────────────────────────────────┐
        │ 2. DTO Deserialization         │
        └────┬───────────────────────────┘
             │ Type Error?
             ├─ YES → GlobalExceptionHandler.handleInvalidFormat()
             │        → HTTP 400 Bad Request
             │        → Message: "Invalid data type in field: X"
             │
             └─ NO → Continue
                    │
                    ▼
                ┌────────────────────────────────┐
                │ 3. DTO Validation (@Valid)     │
                └────┬───────────────────────────┘
                     │ Validation Failed?
                     ├─ YES → GlobalExceptionHandler.handleMethodArgumentNotValid()
                     │        → HTTP 400 Bad Request
                     │        → Message: "Validation failed"
                     │        → Errors: {field: message, ...}
                     │
                     └─ NO → Continue to Service
                            │
                            ▼
                        ┌────────────────────────────────┐
                        │ 4. Service Processing          │
                        │ SalesService.receiveSale()     │
                        └────┬───────────────────────────┘
                             │ Business Logic Error?
                             ├─ YES → RuntimeException
                             │        → GlobalExceptionHandler catches
                             │        → HTTP 400 Bad Request
                             │        → Message: "Sale ID is required"
                             │
                             └─ NO → SUCCESS!
                                    │
                                    ▼
                                HTTP 201 Created
```

---

## Idempotency Three-Layer Protection

```
Request: sale_id = "SALE-001"

    │
    ▼
┌─────────────────────────────────────┐
│ LAYER 1: Application Logic (Fast)   │
│                                     │
│ Code:                               │
│ Optional<SalesEntity> existing =    │
│   repo.findBySaleId("SALE-001");   │
│                                     │
│ if (existing.isPresent()) {         │
│   return existing;  ◄── FAST PATH  │
│ }                                   │
└─────────────┬───────────────────────┘
              │
         Found? ┌─────► YES ──► Return immediately
         Not    │              (prevents INSERT)
              NO│
              │ ▼
┌─────────────────────────────────────┐
│ LAYER 2: Database Constraint        │
│                                     │
│ SQL:                                │
│ ALTER TABLE sales ADD CONSTRAINT    │
│   uk_sale_id UNIQUE (sale_id);      │
│                                     │
│ Attempt: INSERT sale_id='SALE-001'  │
│                                     │
│ Result:                             │
│ ├─ If unique: INSERT succeeds       │
│ └─ If duplicate: EXCEPTION raised   │
└─────────────┬───────────────────────┘
              │
         Success? ┌─────► YES ──► Commit, return HTTP 201
         or       │
         Violation│ ▼
              │
┌─────────────────────────────────────┐
│ LAYER 3: Error Recovery             │
│                                     │
│ Code:                               │
│ try {                               │
│   repo.save(entity);                │
│ } catch (                           │
│   DataIntegrityViolationException   │
│   e) {                              │
│   // Handle duplicate               │
│   existing = repo.findBySaleId(...) │
│   return existing;                  │
│ }                                   │
└─────────────┬───────────────────────┘
              │
              ▼
    Return HTTP 200 (Idempotent)
```

---

## Summary

This document provides visual representations of:
1. ✅ Complete request processing flow
2. ✅ Idempotency decision tree
3. ✅ Concurrent request handling
4. ✅ Database state changes
5. ✅ Component architecture
6. ✅ Transaction lifecycle
7. ✅ Error handling flow
8. ✅ Idempotency three-layer protection

---

**Status**: ✅ COMPLETE

**Last Updated**: January 25, 2026
