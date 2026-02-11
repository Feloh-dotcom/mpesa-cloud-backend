# Data Validation Quick Reference

## Three Central Entities Confirmed ✅

### 1. Sales Entity
- **What**: POS sales transactions
- **Authority**: Backend (definitive)
- **Key Validation**:
  - `saleId`: Required, unique
  - `totalAmount`: > 0
  - `tillId`: Required
- **File**: [SalesEntity.java](src/main/java/com/cloud/mpesa/entity/SalesEntity.java)

### 2. Payment Entity
- **What**: M-Pesa payment confirmations
- **Authority**: Backend (verified by Safaricom)
- **Key Validation**:
  - `receiptNumber`: Unique, immutable
  - `amount`: > 0
  - `phoneNumber`: 254XXXXXXXXX format
- **File**: [PaymentEntity.java](src/main/java/com/cloud/mpesa/entity/PaymentEntity.java)

### 3. Device Entity
- **What**: POS terminal registrations
- **Authority**: Backend (master registry)
- **Key Validation**:
  - `tillId`: Unique identifier
  - `status`: ACTIVE | INACTIVE | MAINTENANCE | DECOMMISSIONED
  - Metrics: Auto-updated transaction count and sales total
- **File**: [DeviceEntity.java](src/main/java/com/cloud/mpesa/entity/DeviceEntity.java)

---

## Backend as Authoritative Source ✅

```
All reporting → Backend Database ← Single source of truth
                        ↑
            ┌───────────┬───────────┬──────────┐
            │           │           │          │
         Sales      Payments     Devices   Dashboards
        (Validated) (Verified)  (Registry)  (Read-only)
```

**Principle**: Backend database is the SINGLE source of truth.

---

## Validation Rules Quick Lookup

### Sales
| Field | Rule | Enforced At |
|-------|------|------------|
| saleId | Required, unique | Service + DB |
| totalAmount | > 0 | Service + DB |
| tillId | Required | Service + DB |
| status | PENDING, COMPLETED, SYNCED | Service |

### Payments
| Field | Rule | Enforced At |
|-------|------|------------|
| receiptNumber | Unique, immutable | DB |
| amount | > 0 | Service + DB |
| phoneNumber | 254XXXXXXXXX | Webhook |
| status | PENDING, CONFIRMED, FAILED | Service |

### Devices
| Field | Rule | Enforced At |
|-------|------|------------|
| tillId | Unique | DB |
| status | ACTIVE, INACTIVE, MAINTENANCE, DECOMMISSIONED | Service |
| totalTransactions | Auto-increment | Service |
| totalSalesAmount | Auto-sum | Service |

---

## API Endpoints

### Device Management
```
POST   /api/devices/register              Register device
GET    /api/devices                       Get all
GET    /api/devices/{tillId}              Get by ID
GET    /api/devices/status/active         Get active
GET    /api/devices/status/connected      Get connected
PATCH  /api/devices/{tillId}/status       Update status
GET    /api/devices/health/summary        Health metrics
```

### Sales
```
POST   /api/sales/submit                  Submit sale
GET    /api/sales                         Get all (paginated)
GET    /api/sales/till/{tillId}           Get by till
```

### Payments
```
POST   /api/payments/c2b                  Request payment
GET    /api/payments                      Get all
GET    /api/payments/{receiptNumber}      Get by receipt
```

---

## Validation Layers

```
Layer 1: DTO Validation (@Valid)
Layer 2: Service Business Logic
Layer 3: Database Constraints
Layer 4: Transaction Consistency
```

---

## Files Reference

**Core Entities**:
- [SalesEntity.java](src/main/java/com/cloud/mpesa/entity/SalesEntity.java)
- [PaymentEntity.java](src/main/java/com/cloud/mpesa/entity/PaymentEntity.java)
- [DeviceEntity.java](src/main/java/com/cloud/mpesa/entity/DeviceEntity.java)

**Services**:
- [SalesService.java](src/main/java/com/cloud/mpesa/service/SalesService.java)
- [PaymentService.java](src/main/java/com/cloud/mpesa/service/PaymentService.java)
- [DeviceService.java](src/main/java/com/cloud/mpesa/service/DeviceService.java)

**Controllers**:
- [SalesController.java](src/main/java/com/cloud/mpesa/controller/SalesController.java)
- [MpesaCallbackController.java](src/main/java/com/cloud/mpesa/controller/MpesaCallbackController.java)
- [DeviceController.java](src/main/java/com/cloud/mpesa/controller/DeviceController.java)

**Repositories**:
- [SalesRepository.java](src/main/java/com/cloud/mpesa/repository/SalesRepository.java)
- [PaymentRepository.java](src/main/java/com/cloud/mpesa/repository/PaymentRepository.java)
- [DeviceRepository.java](src/main/java/com/cloud/mpesa/repository/DeviceRepository.java)

**Documentation**:
- [DATA_ENTITIES_AND_VALIDATION.md](DATA_ENTITIES_AND_VALIDATION.md) - Complete guide
- [IMPLEMENTATION_COMPLETE_DATA_VALIDATION.md](IMPLEMENTATION_COMPLETE_DATA_VALIDATION.md) - Implementation details

---

## Key Takeaways

✅ **Three entities** confirmed and validated  
✅ **Backend** is authoritative source of truth  
✅ **Validation rules** enforced at multiple layers  
✅ **Device entity** tracks metrics and status  
✅ **REST APIs** ready for integration  
✅ **Database** constraints ensure integrity  

---

**Status**: Ready for deployment ✅
