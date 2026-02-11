# 🔌 Spring Boot Backend Configuration for UniCenta POS Integration

## Overview
This guide explains the backend changes made to receive sales from UniCenta POS using token-based authentication.

---

## ✅ What's Been Done

### 1. Backend Configuration Updated
- **File**: `application.properties`
- **POS Token**: `e4c1f7a9b6d24d0c8a6e7b1f5c2e9a4d0f3b8a7c6e5d4c3b2a1f0e9d8c7b6a5`
- **Token Header**: `X-POS-TOKEN`
- **Enforcement**: ENABLED (`pos.token.required=true`)

### 2. POS Token Filter Enhanced
- **File**: `PosTokenFilter.java`
- **Location**: `/src/main/java/com/cloud/mpesa/config/PosTokenFilter.java`
- **Features**:
  - Validates POS token on every `/api/sales/**` request
  - Logs detailed token information for debugging
  - Returns HTTP 401 if token is invalid
  - Allows sales submission only with valid token

### 3. Security Chain Configured
- **File**: `SecurityConfig.java`
- **Order**: 
  1. Access Logging Filter (logs all requests)
  2. Rate Limiting Filter (prevents abuse)
  3. POS Token Filter (validates token for `/api/sales/**`)
  4. JWT Authentication Filter (validates JWT for other endpoints)

### 4. Sales Controller
- **File**: `SalesController.java`
- **Endpoints**:
  - `POST /api/sales/submit` - Accepts sales from UniCenta (public, but requires POS token)
  - `POST /api/sales/receive` - Alternative endpoint (also requires POS token)

---

## 🔧 Backend Configuration Explained

### application.properties Settings

```properties
# Token header name that POS must use
pos.token.header=X-POS-TOKEN

# Your UniCenta POS token
pos.token.value=e4c1f7a9b6d24d0c8a6e7b1f5c2e9a4d0f3b8a7c6e5d4c3b2a1f0e9d8c7b6a5

# Enable token validation
pos.token.required=true
```

**How it works:**
- When a POS terminal submits a sale to `/api/sales/submit`
- PosTokenFilter intercepts the request
- Checks if `X-POS-TOKEN` header matches configured token
- If invalid → returns HTTP 401 Unauthorized
- If valid → sale is processed normally

---

## 🧪 Testing the Backend

### Test 1: With Valid Token (Success)
```bash
curl -i -X POST "https://smarteq.shop/api/sales/submit" \
  -H "Content-Type: application/json" \
  -H "X-POS-TOKEN: e4c1f7a9b6d24d0c8a6e7b1f5c2e9a4d0f3b8a7c6e5d4c3b2a1f0e9d8c7b6a5" \
  -d '{
    "saleId": "UNICENTA-001-'$(date +%s)'",
    "totalAmount": 1500.00,
    "itemsCount": 2,
    "paymentMethod": "CASH",
    "customerName": "Test Sale",
    "phoneNumber": "254700000001",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "itemsJson": "[{\"name\":\"Item A\",\"qty\":1,\"price\":500.0}]"
  }'
```

**Expected Response:**
```json
HTTP/1.1 201 Created

{
  "status": "SUCCESS",
  "timestamp": 1769435002677,
  "message": "Sale received and persisted successfully",
  "data": {
    "id": 2,
    "saleId": "UNICENTA-001-1769435002677",
    "totalAmount": 1500.00,
    "itemsCount": 2,
    "paymentMethod": "CASH",
    "customerName": "Test Sale",
    "phoneNumber": "254700000001",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "status": "COMPLETED",
    "createdAt": "2026-01-27T10:30:00"
  }
}
```

---

### Test 2: Without Token (Rejected)
```bash
curl -i -X POST "https://smarteq.shop/api/sales/submit" \
  -H "Content-Type: application/json" \
  -d '{
    "saleId": "UNICENTA-002",
    "totalAmount": 1500.00,
    "itemsCount": 2,
    "paymentMethod": "CASH",
    "customerName": "Test Sale",
    "phoneNumber": "254700000001",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "itemsJson": "[]"
  }'
```

**Expected Response:**
```json
HTTP/1.1 401 Unauthorized

{
  "status": "ERROR",
  "message": "Missing POS token",
  "timestamp": 1769435002677
}
```

---

### Test 3: With Invalid Token (Rejected)
```bash
curl -i -X POST "https://smarteq.shop/api/sales/submit" \
  -H "Content-Type: application/json" \
  -H "X-POS-TOKEN: invalid-token-xyz" \
  -d '{
    "saleId": "UNICENTA-003",
    "totalAmount": 1500.00,
    "itemsCount": 2,
    "paymentMethod": "CASH",
    "customerName": "Test Sale",
    "phoneNumber": "254700000001",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "itemsJson": "[]"
  }'
```

**Expected Response:**
```json
HTTP/1.1 401 Unauthorized

{
  "status": "ERROR",
  "message": "Invalid POS token",
  "timestamp": 1769435002677
}
```

---

## 📊 Request/Response Specification

### Sales Submission Request

**URL**: `POST https://smarteq.shop/api/sales/submit`

**Headers**:
```
Content-Type: application/json
X-POS-TOKEN: e4c1f7a9b6d24d0c8a6e7b1f5c2e9a4d0f3b8a7c6e5d4c3b2a1f0e9d8c7b6a5
```

**Request Body**:
```json
{
  "saleId": "UNIQUE-SALE-ID",
  "totalAmount": 1500.00,
  "itemsCount": 2,
  "paymentMethod": "CASH",
  "customerName": "Customer Name",
  "phoneNumber": "254700000001",
  "tillId": "TILL-001",
  "terminalId": "TERM-001",
  "operatorId": "OP-001",
  "itemsJson": "[{\"name\":\"Item1\",\"qty\":1,\"price\":1000.0}]"
}
```

**Field Validation**:
| Field | Type | Required | Min/Max | Notes |
|-------|------|----------|---------|-------|
| saleId | String | ✅ Yes | 1-100 | Must be unique per sale |
| totalAmount | Decimal | ✅ Yes | >0 | Total transaction amount |
| itemsCount | Integer | ✅ Yes | >0 | Number of items sold |
| paymentMethod | String | ✅ Yes | - | CASH, CARD, MPESA, CHEQUE |
| customerName | String | ❌ No | 0-200 | Optional customer name |
| phoneNumber | String | ❌ No | 0-20 | Optional phone number |
| tillId | String | ✅ Yes | 1-50 | Register/till ID |
| terminalId | String | ✅ Yes | 1-50 | POS terminal ID |
| operatorId | String | ❌ No | 0-50 | Optional cashier ID |
| itemsJson | String | ❌ No | - | JSON array of items |

---

### Success Response (201 Created - New Sale)
```json
{
  "status": "SUCCESS",
  "timestamp": 1769435002677,
  "message": "Sale received and persisted successfully",
  "data": {
    "id": 2,
    "saleId": "UNICENTA-001",
    "totalAmount": 1500.00,
    "itemsCount": 2,
    "paymentMethod": "CASH",
    "customerName": "Test Sale",
    "phoneNumber": "254700000001",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "status": "COMPLETED",
    "createdAt": "2026-01-27T10:30:00.123456"
  }
}
```

---

### Success Response (200 OK - Duplicate Sale)
```json
{
  "status": "SUCCESS",
  "timestamp": 1769435002677,
  "message": "Sale already processed (idempotent response)",
  "data": {
    "id": 2,
    "saleId": "UNICENTA-001",
    "totalAmount": 1500.00,
    ...
  }
}
```

---

### Error Response (400 Bad Request)
```json
{
  "status": "ERROR",
  "timestamp": 1769435002677,
  "message": "Sale ID is required"
}
```

---

### Error Response (401 Unauthorized)
```json
{
  "status": "ERROR",
  "timestamp": 1769435002677,
  "message": "Missing POS token"
}
```

---

## 🔍 Backend Logging

### Where to Find Logs
- **Local**: `logs/app.log`
- **Server**: Check application logs directory

### What to Look For

**Successful Token Validation:**
```
[INFO] ✓ POS token ACCEPTED for request: /api/sales/submit
[INFO] Sale created: UNICENTA-001 | Received at: 2026-01-27 10:30:00
[INFO] Sale broadcasted to dashboard clients: UNICENTA-001
```

**Invalid Token:**
```
[WARNING] ✗ REJECTED: Invalid POS token for request: /api/sales/submit
[WARNING] Token length received: 20, expected length: 64
```

**Missing Token:**
```
[WARNING] ✗ REJECTED: Missing POS token for request: /api/sales/submit
[INFO] Expected header: X-POS-TOKEN
```

---

## 🔄 Real-Time Dashboard Update Flow

```
UniCenta POS sends sale
    ↓
POST /api/sales/submit with X-POS-TOKEN header
    ↓
PosTokenFilter validates token
    ↓ (if valid)
SalesController.submitSale()
    ↓
SalesService.receiveSale()
    ↓
Sale saved to Database
    ↓
broadcastSaleToClients() called
    ↓
SalesWebSocketHandler broadcasts SALE_UPDATE
    ↓
All connected dashboards receive update
    ↓
Sales table updated in real-time ✨
```

---

## ⚙️ Configuration Properties Reference

### Current Settings
```properties
# Token header UniCenta must use
pos.token.header=X-POS-TOKEN

# Token value UniCenta must send
pos.token.value=e4c1f7a9b6d24d0c8a6e7b1f5c2e9a4d0f3b8a7c6e5d4c3b2a1f0e9d8c7b6a5

# Enforcement enabled
pos.token.required=true
```

### Environment Variables
You can override via environment variables:
```bash
# Set via environment
export POS_API_TOKEN="e4c1f7a9b6d24d0c8a6e7b1f5c2e9a4d0f3b8a7c6e5d4c3b2a1f0e9d8c7b6a5"

# Or set JVM property
java -Dpos.token.value="..." -jar app.jar
```

---

## 🛡️ Security Features Enabled

### 1. Token-Based Authentication
- POS terminal sends token in `X-POS-TOKEN` header
- Token validated before processing sales
- Invalid tokens rejected with HTTP 401

### 2. Rate Limiting
- Max 120 requests per minute per IP
- Max 5 requests per second per IP
- Prevents abuse from misconfigured terminals

### 3. Request Logging
- All requests logged for audit trail
- Timestamp and response code recorded
- Useful for troubleshooting

### 4. CORS Enabled
- Dashboard can communicate with backend
- WebSocket connections allowed
- Requests from any origin accepted

---

## ✅ Verification Checklist

Before going live, verify:

- [ ] Backend server is running
- [ ] `pos.token.required=true` is set
- [ ] POS token in application.properties matches UniCenta config
- [ ] Test sale with valid token returns 201
- [ ] Test sale without token returns 401
- [ ] Test sale with invalid token returns 401
- [ ] Sale appears on dashboard within 5 seconds
- [ ] Sale is saved to database
- [ ] Backend logs show "POS token ACCEPTED"
- [ ] No 401 errors in production logs

---

## 🚀 Deployment

### Build the Application
```bash
mvn clean package
```

### Run the Application
```bash
java -jar target/mpesa-cloud-backend-1.0.0.jar
```

### With Environment Variable
```bash
export POS_API_TOKEN="e4c1f7a9b6d24d0c8a6e7b1f5c2e9a4d0f3b8a7c6e5d4c3b2a1f0e9d8c7b6a5"
java -jar target/mpesa-cloud-backend-1.0.0.jar
```

---

## 🆘 Troubleshooting

### Issue: HTTP 401 Unauthorized

**Solution:**
1. Check if POS token matches exactly:
   - Expected: `e4c1f7a9b6d24d0c8a6e7b1f5c2e9a4d0f3b8a7c6e5d4c3b2a1f0e9d8c7b6a5`
   - Check for extra spaces or different characters
2. Verify header name is exactly `X-POS-TOKEN` (case-sensitive)
3. Check backend logs for token validation errors
4. Verify `pos.token.required=true` in application.properties

### Issue: Sales Not Appearing on Dashboard

**Steps to Debug:**
1. Verify sale submission returns HTTP 201
2. Check backend logs for "Sale broadcasted to dashboard clients"
3. Verify database contains the sale:
   ```sql
   SELECT * FROM sales ORDER BY created_at DESC LIMIT 5;
   ```
4. Check WebSocket connection on dashboard (DevTools → Network)
5. Verify POS token is valid and sent correctly

### Issue: Network Error from UniCenta

**Solution:**
1. Verify URL is correct: `https://smarteq.shop/api/sales/submit`
2. Check internet connectivity from POS terminal
3. Check firewall allows outbound HTTPS
4. Verify SSL certificate is valid
5. Test with curl first to isolate the issue

---

## 📝 Summary

**Backend is now configured to:**
1. ✅ Accept sales from UniCenta at `/api/sales/submit`
2. ✅ Validate POS token in `X-POS-TOKEN` header
3. ✅ Reject requests with missing/invalid token
4. ✅ Broadcast sales to all connected dashboards
5. ✅ Log all transactions for audit trail
6. ✅ Rate limit to prevent abuse
7. ✅ Return appropriate HTTP status codes

**Next Step:** Configure UniCenta POS to:
1. Send sales to `https://smarteq.shop/api/sales/submit`
2. Include token `e4c1f7a9b6d24d0c8a6e7b1f5c2e9a4d0f3b8a7c6e5d4c3b2a1f0e9d8c7b6a5` in `X-POS-TOKEN` header
3. Send all required fields in JSON format

---

## 📞 Support

If you need to change the POS token:
1. Update `pos.token.value` in `application.properties`
2. Rebuild and deploy the application
3. Update UniCenta POS configuration with new token
4. Test with curl before going live
