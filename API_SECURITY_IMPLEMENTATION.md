# API Security Implementation Guide

## Overview

This document describes the comprehensive security measures implemented for the M-Pesa Cloud Backend API, including authentication, authorization, rate limiting, access logging, and HTTPS configuration.

---

## 1. AUTHENTICATION METHODS

### 1.1 JWT Token Authentication (Dashboard & Admin)

**Usage**: Primary authentication method for dashboard users and administrators

```bash
# Request with JWT token
curl -X GET http://localhost:8085/api/sales/all \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

**Token Format**: JWT with HS256 algorithm
- **Header**: Authorization: Bearer <token>
- **Duration**: 24 hours (configurable via JWT_EXPIRATION environment variable)
- **Secret**: Stored in JWT_SECRET environment variable

**Configuration**:
```properties
# In application.properties
jwt.secret=${JWT_SECRET:your-secret-key}
jwt.algorithm=HS256
jwt.expiration=86400000  # 24 hours in milliseconds
```

**Production Setup**:
```bash
# Set strong JWT secret (minimum 32 characters)
export JWT_SECRET="your-very-strong-secret-key-minimum-32-characters"
```

### 1.2 API Key Authentication (POS Terminals)

**Usage**: Authentication for POS terminals submitting sales data

```bash
# Request with API key
curl -X POST http://localhost:8085/api/sales/receive \
  -H "X-API-Key: TERM-001-KEY-abc123def456ghi789" \
  -H "X-Terminal-ID: TERM-001" \
  -H "Content-Type: application/json" \
  -d '{
    "saleId": "SALE-001",
    "totalAmount": 5000.00,
    ...
  }'
```

**API Key Format**: `TERM-{ID}-KEY-{random-string}`
- Unique per terminal
- Can be enabled/disabled independently
- Logged with all access attempts

**Registering API Keys**:

```java
// In application startup or admin endpoint
@PostMapping("/admin/api-keys/register")
public ResponseEntity<?> registerApiKey(
        @RequestParam String terminalId,
        @RequestParam String tillId) {
    String apiKey = generateSecureApiKey(terminalId);
    apiKeyValidator.addApiKey(apiKey, terminalId, tillId, "POS Terminal");
    return ResponseEntity.ok().body(new ApiKeyResponse(apiKey, terminalId));
}
```

**Key Management**:
```java
// Enable/disable API keys
apiKeyValidator.disableApiKey(apiKey);  // Revoke access
apiKeyValidator.enableApiKey(apiKey);   // Restore access
apiKeyValidator.isApiKeyEnabled(apiKey); // Check status
```

---

## 2. AUTHORIZATION & ROLE-BASED ACCESS CONTROL

### 2.1 Role Definitions

| Role | Access Level | Use Case |
|------|-------------|----------|
| **ADMIN** | Full access | System administration, user management |
| **DEVELOPER** | API access, logs | Development, debugging, analytics |
| **POS** | Sales endpoints only | POS terminal operations |
| **DASHBOARD** | Dashboard + API | Dashboard users (implicit from JWT) |

### 2.2 Endpoint Protection

```java
// Admin only - user management
@DeleteMapping("/admin/users/{id}")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<?> deleteUser(@PathVariable Long id) { ... }

// Admin and Developers - data analysis
@GetMapping("/api/sales/audit/late-arrivals")
@PreAuthorize("hasAnyRole('ADMIN', 'DEVELOPER')")
public ResponseEntity<?> getLateArrivals() { ... }

// POS terminals - sales submission
@PostMapping("/api/sales/receive")
@PreAuthorize("hasAnyRole('POS', 'ADMIN')")
public ResponseEntity<?> receiveSale(@Valid @RequestBody SalesRequest req) { ... }
```

---

## 3. RATE LIMITING

### 3.1 Configuration

**Token Bucket Algorithm**
- **Per-client limiting**: Identified by Terminal ID or IP address
- **Burst capacity**: 120 requests per minute
- **Sustained rate**: 5 requests per second

```properties
# In application.properties
ratelimit.enabled=true
ratelimit.pos.requests-per-minute=120
ratelimit.pos.requests-per-second=5
```

### 3.2 Rate Limit Headers

Responses include rate limit information:

```
HTTP/1.1 200 OK
X-RateLimit-Remaining: 95
...
```

When limit exceeded:

```
HTTP/1.1 429 Too Many Requests
X-RateLimit-Retry-After: 45
Content-Type: application/json

{
  "status": "ERROR",
  "message": "Rate limit exceeded. Retry after 45 seconds"
}
```

### 3.3 Client Identification

Rate limits are applied per client using (in order of preference):
1. **Terminal ID** (from X-Terminal-ID header)
2. **API Key terminal** (from X-API-Key header)
3. **IP Address** (from X-Forwarded-For or remote address)

```bash
# Best: Include terminal ID for accurate rate limiting
curl -X POST http://localhost:8085/api/sales/receive \
  -H "X-API-Key: TERM-001-KEY-abc123" \
  -H "X-Terminal-ID: TERM-001" \
  ...
```

---

## 4. ACCESS LOGGING & MONITORING

### 4.1 Access Log Location

```
logs/access-audit.log
```

**Log Format**:
```
REQUEST_ID=REQ-1705939200000-5742 | CLIENT_IP=192.168.1.100 | TERMINAL=TERM-001 | AUTH=YES | METHOD=POST | PATH=/api/sales/receive | QUERY= | STATUS=REQUEST_RECEIVED

REQUEST_ID=REQ-1705939200000-5742 | COMPLETION | CLIENT_IP=192.168.1.100 | TERMINAL=TERM-001 | METHOD=POST | PATH=/api/sales/receive | STATUS=201 | DURATION=45ms | RESULT=SUCCESS

SECURITY_EVENT | REQUEST_ID=REQ-1705939200012-1234 | EVENT_TYPE=FAILED_REQUEST | CLIENT_IP=192.168.1.101 | TERMINAL=NONE | DETAILS=Status: 400 | TIMESTAMP=2026-01-25 14:30:00.000
```

### 4.2 Monitored Events

- **REQUEST_RECEIVED**: Initial API request
- **REQUEST_COMPLETED**: Request successfully processed
- **FAILED_REQUEST**: HTTP 4xx or 5xx status
- **RATE_LIMIT_EXCEEDED**: Rate limit triggered
- **AUTHENTICATION_FAILED**: Invalid token/key
- **REQUEST_ERROR**: Unexpected exception

### 4.3 Analyzing Logs

```bash
# View latest access logs
tail -f logs/access-audit.log

# Find failed requests
grep "FAILED_REQUEST\|AUTHENTICATION_FAILED" logs/access-audit.log

# Find rate limit violations
grep "RATE_LIMIT_EXCEEDED" logs/access-audit.log

# Find requests from specific terminal
grep "TERMINAL=TERM-001" logs/access-audit.log

# Count requests per hour
grep "REQUEST_RECEIVED" logs/access-audit.log | \
  cut -d'|' -f3 | sort | uniq -c
```

---

## 5. HTTPS & SSL/TLS CONFIGURATION

### 5.1 Generate Self-Signed Certificate (Development)

```bash
# Create PKCS12 keystore
keytool -genkey \
  -alias mpesa \
  -storetype PKCS12 \
  -keyalg RSA \
  -keysize 2048 \
  -keystore keystore.p12 \
  -validity 365 \
  -storepass changeit

# When prompted:
# First and Last Name: mpesa.example.com
# Organizational Unit: IT
# Organization: Your Company
# City: Nairobi
# State: Nairobi
# Country Code: KE
```

### 5.2 Install Certificate (Production)

**Option 1: Self-signed for testing**
```bash
# Place keystore.p12 in src/main/resources/
export SSL_KEYSTORE_PATH="classpath:keystore.p12"
export SSL_KEYSTORE_PASSWORD="changeit"
```

**Option 2: Let's Encrypt (Recommended for production)**
```bash
# Generate certificate with Certbot
sudo certbot certonly -d smarteq.shop

# Convert to PKCS12
sudo openssl pkcs12 -export \
  -in /etc/letsencrypt/live/smarteq.shop/fullchain.pem \
  -inkey /etc/letsencrypt/live/smarteq.shop/privkey.pem \
  -out keystore.p12 \
  -name mpesa

# Set permissions
sudo chown app:app keystore.p12
chmod 400 keystore.p12
```

### 5.3 HTTPS Configuration

```properties
# Enable HTTPS
server.ssl.enabled=true
server.ssl.key-store=${SSL_KEYSTORE_PATH:classpath:keystore.p12}
server.ssl.key-store-password=${SSL_KEYSTORE_PASSWORD:changeit}
server.ssl.key-store-type=PKCS12
server.ssl.key-alias=mpesa

# TLS versions and ciphers
server.ssl.enabled-protocols=TLSv1.2,TLSv1.3
server.ssl.ciphers=ECDHE-RSA-AES256-GCM-SHA384,ECDHE-ECDSA-AES256-GCM-SHA384,ECDHE-RSA-AES128-GCM-SHA256

# Security headers
server.servlet.session.cookie.secure=true
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.same-site=strict
```

### 5.4 Verify HTTPS

```bash
# Test SSL/TLS configuration
openssl s_client -connect smarteq.shop:8085

# Check certificate validity
openssl x509 -in keystore.p12 -text -noout

# Verify using curl
curl -v --cacert ca.crt https://smarteq.shop/api/health/status
```

---

## 6. SECURITY FILTER CHAIN

Requests are processed through security filters in this order:

```
1. AccessLoggingFilter
   ↓ (Logs all requests)
2. RateLimitingFilter
   ↓ (Rate limits POS endpoints)
3. JwtAuthenticationFilter
   ↓ (Validates JWT or API Key)
4. SecurityFilterChain
   ↓ (Enforces authorization rules)
5. Business Logic
```

---

## 7. ENVIRONMENT VARIABLES

### Production Setup

```bash
# JWT Configuration
export JWT_SECRET="your-very-strong-secret-key-minimum-32-characters"
export JWT_EXPIRATION=86400000

# SSL/TLS Configuration
export SSL_KEYSTORE_PATH="/path/to/keystore.p12"
export SSL_KEYSTORE_PASSWORD="your-secure-password"

# Security Settings
export API_KEYS_ENABLED=true
export RATELIMIT_ENABLED=true
export ACCESS_LOG_ENABLED=true

# Rate Limiting
export RATELIMIT_POS_REQUESTS_PER_MINUTE=120
export RATELIMIT_POS_REQUESTS_PER_SECOND=5
```

### Startup Command

```bash
java -jar mpesa-cloud-backend-1.0.0.jar \
  --jwt.secret="$JWT_SECRET" \
  --server.ssl.key-store="$SSL_KEYSTORE_PATH" \
  --server.ssl.key-store-password="$SSL_KEYSTORE_PASSWORD"
```

---

## 8. SECURITY BEST PRACTICES

### 8.1 For POS Terminals

1. **Use API Keys, not passwords**
   - Safer than password authentication
   - Can be revoked independently
   - Don't expose in code

2. **Always use HTTPS**
   ```bash
   # ✓ Correct
   https://smarteq.shop/api/sales/receive
   
   # ✗ Wrong
   http://smarteq.shop/api/sales/receive
   ```

3. **Include Terminal ID**
   ```bash
   curl -X POST https://smarteq.shop/api/sales/receive \
     -H "X-API-Key: TERM-001-KEY-abc123" \
     -H "X-Terminal-ID: TERM-001" \
     ...
   ```

4. **Handle Rate Limits Gracefully**
   ```java
   if (response.getStatus() == 429) {
       long retryAfter = Long.parseLong(
           response.getHeader("X-RateLimit-Retry-After"));
       Thread.sleep(retryAfter * 1000);
       // Retry request
   }
   ```

### 8.2 For Dashboard Users

1. **Store JWT Tokens Securely**
   - Use HttpOnly cookies (cannot be accessed by JavaScript)
   - Set Secure flag (only sent over HTTPS)
   - Set SameSite=Strict (CSRF protection)

2. **Auto-logout on Token Expiry**
   ```javascript
   if (response.status === 401) {
       // Token expired
       logout();
       redirectToLogin();
   }
   ```

3. **Never Expose Tokens in URLs**
   ```javascript
   // ✗ Wrong
   window.location = `/api/sales?token=${jwtToken}`;
   
   // ✓ Correct
   fetch('/api/sales', {
       headers: {'Authorization': `Bearer ${jwtToken}`}
   });
   ```

### 8.3 System Administration

1. **Rotate API Keys Regularly**
   ```bash
   # Disable old key
   apiKeyValidator.disableApiKey(oldKey);
   
   # Issue new key to terminal
   newKey = generateSecureApiKey(terminalId);
   apiKeyValidator.addApiKey(newKey, terminalId, tillId);
   ```

2. **Monitor Security Logs Daily**
   ```bash
   # Check for suspicious activity
   grep "AUTHENTICATION_FAILED\|RATE_LIMIT" logs/access-audit.log
   ```

3. **Update JWT Secret Periodically**
   - Invalidates all existing tokens
   - Forces re-authentication
   - Perform during maintenance window

4. **Review Rate Limit Patterns**
   - Detect DDoS attacks early
   - Adjust limits based on legitimate usage

---

## 9. TROUBLESHOOTING

### 9.1 "Invalid API Key" Error

```bash
# Check API key is correct
# Verify terminal ID matches
# Ensure API key is enabled

# View registered keys (admin endpoint)
GET /admin/api-keys
```

### 9.2 "Rate Limit Exceeded" (429)

```bash
# Wait for retry period specified in header
curl -i https://smarteq.shop/api/sales/receive
# Look for: X-RateLimit-Retry-After: 45

# If legitimate heavy usage, adjust limits:
export RATELIMIT_POS_REQUESTS_PER_MINUTE=240
```

### 9.3 SSL/TLS Certificate Errors

```bash
# Verify certificate is valid
openssl x509 -in keystore.p12 -text -noout

# Check if certificate is expired
openssl x509 -enddate -noout -in keystore.p12

# Verify certificate matches domain
# Common name (CN) should match smarteq.shop
```

### 9.4 "Token Expired" (401)

```bash
# Request new JWT token
POST /api/auth/login
{
  "username": "user@example.com",
  "password": "password"
}

# Response includes new token
{
  "token": "eyJhbGciOiJIUzI1NiI..."
}
```

---

## 10. COMPLIANCE & SECURITY STANDARDS

### 10.1 Standards Compliance

- **PCI DSS**: Secure API payment processing
- **GDPR**: User data protection
- **OWASP**: Top 10 vulnerability prevention
  - SQL Injection: Parameterized queries ✓
  - Authentication: JWT + API Keys ✓
  - Authorization: Role-based access ✓
  - Sensitive Data: HTTPS encryption ✓
  - Access Control: Audit logging ✓

### 10.2 Security Audit Checklist

- [ ] HTTPS enabled in production
- [ ] JWT_SECRET environment variable set
- [ ] SSL certificate valid and not expired
- [ ] API keys distributed securely
- [ ] Rate limiting enabled
- [ ] Access logs being collected
- [ ] No hardcoded credentials in code
- [ ] Database connections encrypted
- [ ] Security headers configured
- [ ] Regular security reviews scheduled

---

## 11. INCIDENT RESPONSE

### 11.1 Suspected Security Breach

1. **Immediate Actions**
   ```bash
   # Disable all API keys
   apiKeyValidator.disableAllKeys();
   
   # Force new JWT secret
   export JWT_SECRET="new-emergency-secret"
   
   # Restart application
   systemctl restart mpesa-backend
   ```

2. **Investigation**
   ```bash
   # Check access logs for suspicious activity
   grep "FAILED\|ERROR" logs/access-audit.log
   
   # Identify affected terminals
   grep "AUTHENTICATION_FAILED" logs/access-audit.log | \
     cut -d'|' -f3 | sort | uniq -c
   ```

3. **Recovery**
   - Issue new API keys to legitimate terminals
   - Update JWT secret to known value
   - Verify database integrity
   - Restore from backup if needed

### 11.2 Rate Limit Attacks

```bash
# Identify attacking IP
grep "RATE_LIMIT_EXCEEDED" logs/access-audit.log | head -20

# Block IP at firewall level
sudo ufw block from 192.168.1.100

# Or increase rate limits temporarily if legitimate
export RATELIMIT_POS_REQUESTS_PER_MINUTE=240
```

---

## 12. SECURITY CONTACTS & SUPPORT

For security issues:
- Email: security@smarteq.shop
- Report vulnerabilities: [responsible disclosure policy]
- Security updates: Follow GitHub releases

---

**Document Version**: 1.0  
**Last Updated**: 2026-01-25  
**Next Review**: 2026-02-25
