# API Security Quick Reference

## Authentication Methods

### JWT Token (Dashboard Users)
```bash
curl -H "Authorization: Bearer eyJhbGciOiJIUzI1NiI..." \
  https://smarteq.shop/api/sales/all
```

### API Key (POS Terminals)
```bash
curl -H "X-API-Key: TERM-001-KEY-abc123" \
  -H "X-Terminal-ID: TERM-001" \
  https://smarteq.shop/api/sales/receive \
  -d '{...}'
```

---

## Configuration

### Enable HTTPS
```properties
server.ssl.enabled=true
server.ssl.key-store=classpath:keystore.p12
server.ssl.key-store-password=${SSL_KEYSTORE_PASSWORD}
```

### Set JWT Secret
```bash
export JWT_SECRET="min-32-character-strong-secret"
```

### Enable Rate Limiting
```properties
ratelimit.enabled=true
ratelimit.pos.requests-per-minute=120
ratelimit.pos.requests-per-second=5
```

### Enable Access Logging
```properties
access-log.enabled=true
```

---

## Endpoints

| Endpoint | Auth Required | Rate Limited |
|----------|---------------|--------------|
| POST /api/sales/receive | API Key or JWT | ✓ POS |
| POST /api/sales/submit | API Key or JWT | ✓ POS |
| GET /api/sales | JWT only | ✗ |
| GET /api/sales/{id}/audit-trail | JWT only | ✗ |
| POST /api/auth/login | None | ✗ |
| POST /api/mpesa/c2b/confirmation | None | ✗ |

---

## Response Codes

| Code | Meaning |
|------|---------|
| 200 | Success |
| 201 | Created (new sale) |
| 400 | Bad request (validation error) |
| 401 | Unauthorized (missing/invalid auth) |
| 403 | Forbidden (insufficient permissions) |
| 429 | Too many requests (rate limited) |
| 500 | Server error |

---

## Rate Limit Response

```json
HTTP/1.1 429 Too Many Requests
X-RateLimit-Retry-After: 45

{
  "status": "ERROR",
  "message": "Rate limit exceeded. Retry after 45 seconds"
}
```

---

## Security Headers

| Header | Purpose |
|--------|---------|
| X-API-Key | API key for authentication |
| X-Terminal-ID | Identify POS terminal |
| Authorization | JWT token (Bearer format) |
| X-RateLimit-Remaining | Requests remaining |
| X-RateLimit-Retry-After | Seconds until retry |

---

## Environment Variables

```bash
# Authentication
JWT_SECRET=your-min-32-char-secret
JWT_EXPIRATION=86400000

# HTTPS/SSL
SSL_KEYSTORE_PATH=/path/to/keystore.p12
SSL_KEYSTORE_PASSWORD=password

# Security
API_KEYS_ENABLED=true
RATELIMIT_ENABLED=true
ACCESS_LOG_ENABLED=true

# Rate Limiting
RATELIMIT_POS_REQUESTS_PER_MINUTE=120
RATELIMIT_POS_REQUESTS_PER_SECOND=5
```

---

## Monitoring

### View Access Logs
```bash
tail -f logs/access-audit.log
```

### Find Failed Requests
```bash
grep "FAILED_REQUEST\|AUTHENTICATION_FAILED" logs/access-audit.log
```

### Find Rate Limit Events
```bash
grep "RATE_LIMIT" logs/access-audit.log
```

### Check Specific Terminal
```bash
grep "TERMINAL=TERM-001" logs/access-audit.log
```

---

## POS Terminal Integration

### 1. Obtain API Key
Contact system administrator to register terminal:
```
Terminal ID: TERM-001
Till ID: TILL-001
```

### 2. Include in Every Request
```bash
curl -X POST https://smarteq.shop/api/sales/receive \
  -H "X-API-Key: TERM-001-KEY-abc123" \
  -H "X-Terminal-ID: TERM-001" \
  -H "Content-Type: application/json" \
  -d '{
    "saleId": "SALE-001",
    "totalAmount": 5000,
    ...
  }'
```

### 3. Handle Rate Limits
```
If: HTTP 429 (Too Many Requests)
Look at: X-RateLimit-Retry-After header
Wait that many seconds before retrying
```

### 4. Handle Auth Errors
```
If: HTTP 401 (Unauthorized)
Check:
- API key is correct
- API key is enabled (not revoked)
- API key includes X-Terminal-ID header
```

---

## Admin Tasks

### Register New API Key
```bash
# Contact admin or use admin endpoint
POST /admin/api-keys/register
{
  "terminalId": "TERM-002",
  "tillId": "TILL-002"
}
```

### Revoke API Key
```java
apiKeyValidator.disableApiKey("TERM-001-KEY-abc123");
```

### Emergency: Reset All Security
```bash
# Disable all API keys
apiKeyValidator.clearAllBuckets();

# Set new JWT secret
export JWT_SECRET="emergency-new-secret-very-long-and-secure"

# Restart application
systemctl restart mpesa-backend
```

---

## Troubleshooting

| Problem | Solution |
|---------|----------|
| 401 Unauthorized | Check API key/JWT token is valid |
| 429 Rate Limited | Wait for X-RateLimit-Retry-After seconds |
| SSL Certificate Error | Verify keystore.p12 exists and password is correct |
| "Invalid API Key" | Ensure API key is registered and enabled |
| Token Expired | Login again to get new JWT token |

---

## Security Checklist (Production)

- [ ] HTTPS enabled (server.ssl.enabled=true)
- [ ] JWT secret set (JWT_SECRET env var)
- [ ] SSL keystore configured
- [ ] API keys distributed to terminals
- [ ] Rate limiting enabled
- [ ] Access logging enabled
- [ ] No credentials in code
- [ ] Logs monitored regularly
- [ ] Certificate not expired
- [ ] Firewall configured

---

**Last Updated**: 2026-01-25  
**Support**: security@smarteq.shop
