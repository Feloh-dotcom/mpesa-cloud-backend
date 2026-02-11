# REST API Quick Reference

## All Endpoints at a Glance

### Sales API
```
POST   /api/sales/receive                 → 201 Created (new sale)
GET    /api/sales                         → 200 OK (all sales, paginated)
GET    /api/sales/{saleId}                → 200 OK or 404 Not Found
GET    /api/sales/till/{tillId}           → 200 OK (sales by till)
GET    /api/sales/method/{paymentMethod}  → 200 OK (by payment method)
GET    /api/sales/latest/{limit}          → 200 OK (latest N sales)
GET    /api/sales/health                  → 200 OK (no auth needed)
```

### Payments API
```
GET    /api/payments                      → 200 OK (all payments)
GET    /api/payments/{receiptNumber}      → 200 OK or 404 Not Found
POST   /api/mpesa/c2b/confirmation       → 200 OK (Safaricom webhook - no auth)
```

### Devices API
```
POST   /api/devices/register              → 201 Created (new device)
GET    /api/devices                       → 200 OK (all devices)
GET    /api/devices/{tillId}              → 200 OK or 404 Not Found
GET    /api/devices/status/active         → 200 OK (active devices)
GET    /api/devices/status/connected      → 200 OK (connected devices)
PATCH  /api/devices/{tillId}/status       → 200 OK (update status)
GET    /api/devices/health/summary        → 200 OK (health stats)
```

### Health Check
```
GET    /health                            → 200 OK (no auth needed)
```

---

## HTTP Status Codes

| Code | When | Example |
|------|------|---------|
| **200** | GET/PATCH success | `GET /api/sales` |
| **201** | POST success | `POST /api/sales/receive` |
| **400** | Bad request | Invalid amount: -100 |
| **401** | No token | Missing Authorization header |
| **404** | Not found | Sale doesn't exist |
| **500** | Server error | Database error |

---

## Authentication

### Public Endpoints (No Token Needed)
```
- /api/mpesa/c2b/confirmation   (Safaricom)
- /health                        (System health)
- /api/auth/login                (Login)
- /ws/**                         (WebSocket)
```

### Protected Endpoints (JWT Token Required)
```
- /api/sales/**
- /api/payments/**
- /api/devices/**
```

**Get Token**:
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -d '{"username":"admin","password":"admin123"}'
```

**Use Token**:
```bash
curl -H "Authorization: Bearer YOUR_TOKEN" \
  http://localhost:8080/api/sales
```

---

## Request/Response Format

### Success (200/201)
```json
{
  "status": "SUCCESS",
  "message": "Operation successful",
  "timestamp": 1706163600000,
  "data": { /* response data */ }
}
```

### Error (400/404/500)
```json
{
  "status": "ERROR",
  "message": "Error description",
  "code": "ERROR_CODE",
  "timestamp": 1706163600000
}
```

---

## Common Requests

### Submit Sale
```bash
curl -X POST http://localhost:8080/api/sales/receive \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "saleId":"SALE-001",
    "totalAmount":5000,
    "tillId":"TILL-001"
  }'
```

### Get Latest 10 Sales
```bash
curl http://localhost:8080/api/sales/latest/10 \
  -H "Authorization: Bearer $TOKEN"
```

### Register Device
```bash
curl -X POST http://localhost:8080/api/devices/register \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "tillId":"TILL-001",
    "terminalId":"TERM-001"
  }'
```

### Check Health
```bash
curl http://localhost:8080/health
```

---

## Network Access

✅ **Reachable From**:
- Localhost: `http://localhost:8080`
- POS Network: `http://192.168.1.x:8080`
- Production: `https://smarteq.shop`
- Frontend: `http://localhost:3000`

✅ **Allowed Methods**: GET, POST, PUT, PATCH, DELETE

✅ **Firewall**: Ports 8080 (HTTP), 443 (HTTPS)

---

## Testing Tools

1. **Postman**: Import `M-Pesa-Backend-API-Complete.postman_collection.json`
2. **cURL**: See examples in [API_TESTING_GUIDE.md](API_TESTING_GUIDE.md)
3. **Bash Script**: Run automated tests with `test-api.sh`

---

## Response Codes by Endpoint

| Endpoint | Success | Error |
|----------|---------|-------|
| POST /sales | 201 | 400 (invalid), 401 (auth) |
| GET /sales | 200 | 401 (auth) |
| GET /sales/404 | 404 | 401 (auth) |
| POST /devices | 201 | 400 (invalid), 409 (duplicate) |
| GET /payments | 200 | 401 (auth) |
| POST /mpesa/c2b | 200 | 400 (invalid) |

---

## Top 5 Most Used Endpoints

1. **Submit Sale**: `POST /api/sales/receive` → 201
2. **Get Sales**: `GET /api/sales` → 200
3. **Get Latest**: `GET /api/sales/latest/10` → 200
4. **Register Device**: `POST /api/devices/register` → 201
5. **Health Check**: `GET /health` → 200

---

## Troubleshooting

**401 Unauthorized**
→ Missing/invalid JWT token. Login first.

**400 Bad Request**
→ Check required fields (saleId, totalAmount, tillId)
→ Amount must be > 0

**404 Not Found**
→ Resource doesn't exist
→ Check ID/path parameters

**500 Internal Server Error**
→ Server/database error
→ Check logs for details

**CORS Error**
→ Origin not allowed
→ Check CorsConfig.java for allowed origins

---

## Quick Links

- 📖 [Full Documentation](REST_API_ENDPOINTS.md)
- 🧪 [Testing Guide](API_TESTING_GUIDE.md)
- 📮 [Postman Collection](M-Pesa-Backend-API-Complete.postman_collection.json)
- ✅ [Status Report](REST_API_EXPOSURE_COMPLETE.md)

---

**All endpoints ready for production use** ✅
