# Security Implementation Deployment Checklist

## Pre-Deployment (Development)

- [ ] Review API_SECURITY_QUICK_REFERENCE.md
- [ ] Review API_SECURITY_IMPLEMENTATION.md
- [ ] Understand JWT token flow
- [ ] Understand API key authentication
- [ ] Test locally with both auth methods

## Local Testing

### Build
```bash
mvn clean package -DskipTests
ls -lah target/mpesa-cloud-backend-1.0.0.jar
```

- [ ] Build succeeds
- [ ] JAR created (50-80 MB)
- [ ] No compilation errors

### Local Development Run
```bash
export JWT_SECRET="local-dev-secret-minimum-32-characters"
export SSL_KEYSTORE_PASSWORD="changeit"

java -jar target/mpesa-cloud-backend-1.0.0.jar \
  --server.ssl.enabled=false \
  --ratelimit.enabled=true \
  --access-log.enabled=true
```

- [ ] Application starts
- [ ] Logs show startup message
- [ ] No SSL errors (since disabled locally)

### Test Authentication
```bash
# Test JWT
curl -X POST http://localhost:8085/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Nyati254@"}'
```

- [ ] JWT login works
- [ ] Token received in response

```bash
# Test API Key
curl -X POST http://localhost:8085/api/sales/receive \
  -H "X-API-Key: TERM-001-KEY-abc123def456ghi789" \
  -H "X-Terminal-ID: TERM-001" \
  -H "Content-Type: application/json" \
  -d '{"saleId":"TEST-001","totalAmount":1000,"tillId":"TILL-001"}'
```

- [ ] API key auth works
- [ ] Sale created with status 201

### Test Rate Limiting
```bash
for i in {1..10}; do
  curl -w "Status: %{http_code}\n" -o /dev/null \
    -H "X-API-Key: TERM-001-KEY-abc123def456ghi789" \
    http://localhost:8085/api/sales/receive \
    -d '{"saleId":"TEST-'$i'","totalAmount":1000,"tillId":"TILL-001"}' 2>/dev/null
done
```

- [ ] First 5-6 requests return 201
- [ ] Later requests return 429 (rate limited)
- [ ] X-RateLimit-Retry-After header present

### Check Logs
```bash
tail -20 logs/access-audit.log
```

- [ ] Access logs being written
- [ ] REQUEST_RECEIVED and COMPLETION entries visible
- [ ] CLIENT_IP shows localhost

## Production Deployment

### Step 1: Certificate Setup

```bash
# Generate keystore
keytool -genkey -alias mpesa -storetype PKCS12 \
  -keyalg RSA -keysize 2048 \
  -keystore keystore.p12 -validity 365 \
  -storepass MySecurePassword123
```

- [ ] keystore.p12 created
- [ ] Keystore password stored securely

### Step 2: Environment Configuration

Create `/opt/mpesa/.env`:
```bash
JWT_SECRET="your-very-strong-secret-key-minimum-32-characters"
JWT_EXPIRATION=86400000
SSL_KEYSTORE_PATH="/opt/mpesa/keystore.p12"
SSL_KEYSTORE_PASSWORD="MySecurePassword123"
API_KEYS_ENABLED=true
RATELIMIT_ENABLED=true
ACCESS_LOG_ENABLED=true
RATELIMIT_POS_REQUESTS_PER_MINUTE=120
RATELIMIT_POS_REQUESTS_PER_SECOND=5
DATABASE_URL="jdbc:mysql://localhost:3306/mpesa_cloud"
DB_USER="mpesa_user"
DB_PASSWORD="secure_db_password"
```

- [ ] .env file created
- [ ] All variables set
- [ ] File permissions: 600 (chmod 600 .env)
- [ ] No .env committed to git

### Step 3: Application Setup

```bash
# Copy files to production
sudo cp target/mpesa-cloud-backend-1.0.0.jar /opt/mpesa/
sudo cp keystore.p12 /opt/mpesa/
sudo mkdir -p /opt/mpesa/logs
sudo chown -R app:app /opt/mpesa
```

- [ ] JAR copied to /opt/mpesa/
- [ ] keystore.p12 copied
- [ ] logs directory created
- [ ] Permissions set (app:app)

### Step 4: Systemd Service

Create `/etc/systemd/system/mpesa-backend.service`

```bash
sudo systemctl daemon-reload
sudo systemctl enable mpesa-backend.service
sudo systemctl start mpesa-backend.service
sudo systemctl status mpesa-backend.service
```

- [ ] Service file created
- [ ] Service enabled
- [ ] Service started
- [ ] Service status shows running

### Step 5: Firewall Configuration

```bash
sudo ufw allow 8085/tcp
sudo ufw allow 3306/tcp  # MySQL local only
```

- [ ] UFW rules added
- [ ] Port 8085 accessible
- [ ] Port 3306 restricted (localhost only)

### Step 6: Register POS Keys

```bash
# Use admin endpoint or direct database
curl -X POST https://smarteq.shop/admin/api-keys/register \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d '{"terminalId":"TERM-001","tillId":"TILL-001"}'
```

- [ ] API keys generated
- [ ] Keys distributed to POS terminals
- [ ] Distribution method documented

### Step 7: Testing in Production

#### Test HTTPS
```bash
curl -v https://smarteq.shop/api/health/status
```

- [ ] HTTPS connection successful
- [ ] TLSv1.2 or TLSv1.3 shown
- [ ] Certificate is valid
- [ ] HTTP 200 response

#### Test JWT Auth
```bash
TOKEN=$(curl -s -X POST https://smarteq.shop/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin_password"}' \
  | jq -r '.data.token')

curl -H "Authorization: Bearer $TOKEN" \
  https://smarteq.shop/api/sales/all
```

- [ ] Login returns token
- [ ] API call with token succeeds
- [ ] Response contains sales data

#### Test API Key Auth
```bash
curl -X POST https://smarteq.shop/api/sales/receive \
  -H "X-API-Key: TERM-001-KEY-abc123" \
  -H "X-Terminal-ID: TERM-001" \
  -H "Content-Type: application/json" \
  -d '{"saleId":"PROD-TEST-001","totalAmount":1000,"tillId":"TILL-001"}'
```

- [ ] HTTP 201 response
- [ ] Sale created in database
- [ ] API key works

#### Test Rate Limiting
```bash
# Rapid fire requests
for i in {1..8}; do
  curl -X POST https://smarteq.shop/api/sales/receive \
    -H "X-API-Key: TERM-001-KEY-abc123" \
    -H "X-Terminal-ID: TERM-001" \
    -H "Content-Type: application/json" \
    -w "Status: %{http_code}\n" -o /dev/null \
    -d '{"saleId":"RATE-TEST-'$i'","totalAmount":1000,"tillId":"TILL-001"}' 2>/dev/null
done
```

- [ ] First few return 201
- [ ] Later ones return 429
- [ ] Wait for X-RateLimit-Retry-After, then retry succeeds

#### Check Access Logs
```bash
tail -f /opt/mpesa/logs/access-audit.log
```

- [ ] Logs contain request data
- [ ] Shows REQUEST_ID, CLIENT_IP, TERMINAL, PATH, STATUS
- [ ] COMPLETION entries show duration

### Step 8: Performance Verification

```bash
# Check resource usage
ps aux | grep mpesa-cloud-backend
# Memory usage should be < 2GB initially

# Check database connections
mysql -u root -p -e "SHOW PROCESSLIST;"
# Should see 1-2 connections

# Check file descriptors
lsof -p $(pgrep -f mpesa-cloud-backend) | wc -l
# Should be reasonable number (< 5000)
```

- [ ] Memory usage acceptable
- [ ] Database connections normal
- [ ] No resource exhaustion

### Step 9: Security Hardening

```bash
# Verify no default credentials
grep -r "changeit\|Nyati254" /opt/mpesa/ 2>/dev/null
# Should return only your intentional entries
```

- [ ] JWT_SECRET is strong (32+ chars)
- [ ] SSL_KEYSTORE_PASSWORD is changed
- [ ] .env not readable by other users
- [ ] No credentials in application logs
- [ ] No credentials in access logs

### Step 10: Monitoring Setup

```bash
# Set up log rotation (automatic via Spring Boot)
ls -la /opt/mpesa/logs/

# Monitor access logs daily
tail -100 /opt/mpesa/logs/access-audit.log | grep "FAILED\|ERROR"
```

- [ ] Log rotation configured
- [ ] Access logs being collected
- [ ] Monitoring dashboard set up
- [ ] Alert rules configured for errors

## Post-Deployment

### Week 1
- [ ] Monitor access logs daily
- [ ] Check for authentication failures
- [ ] Verify rate limiting working as expected
- [ ] Monitor resource usage

### Week 2-4
- [ ] Review security logs for patterns
- [ ] Confirm all terminals using API keys
- [ ] Test automatic log rotation
- [ ] Verify certificate renewal (if Let's Encrypt)

### Monthly
- [ ] Review comprehensive security logs
- [ ] Audit API key usage
- [ ] Check certificate expiration date
- [ ] Consider rotating API keys
- [ ] Review rate limiting patterns

### Quarterly
- [ ] Update JWT secret (causes re-authentication)
- [ ] Review firewall rules
- [ ] Audit user access levels
- [ ] Test disaster recovery procedures

## Troubleshooting Reference

### SSL Certificate Error
```bash
openssl x509 -enddate -noout -in /opt/mpesa/keystore.p12
keytool -list -v -keystore /opt/mpesa/keystore.p12 -storepass MyPassword
```

### Authentication Failures
```bash
grep "AUTHENTICATION_FAILED" /opt/mpesa/logs/access-audit.log
# Check API key is correct and enabled
```

### Rate Limiting Issues
```bash
grep "RATE_LIMIT" /opt/mpesa/logs/access-audit.log
# Adjust RATELIMIT_POS_REQUESTS_PER_MINUTE if needed
```

### Application Won't Start
```bash
sudo journalctl -u mpesa-backend.service -n 50
# Check for missing environment variables
# Verify keystore file exists and password is correct
```

---

## Security Audit Verification

Run these commands to verify security is working:

```bash
# 1. Verify HTTPS
curl -v https://smarteq.shop/api/health/status 2>&1 | grep -E "TLS|Certificate|200"

# 2. Verify authentication required
curl -X GET https://smarteq.shop/api/sales/all 2>&1 | grep -E "401|Unauthorized"

# 3. Verify rate limiting
for i in {1..10}; do curl -s -o /dev/null -w "%{http_code} "; done; echo

# 4. Verify access logs
tail -1 /opt/mpesa/logs/access-audit.log | grep -q "REQUEST_ID" && echo "✓ Access logs working"

# 5. Verify API key auth
curl -H "X-API-Key: TERM-001-KEY-abc123" -X POST https://smarteq.shop/api/sales/receive -d '{}' 2>&1 | grep -E "201|400" && echo "✓ API key working"
```

Expected output:
```
✓ HTTPS enabled (TLSv1.3)
✓ Authentication required (401)
✓ Rate limiting (429 after limit)
✓ Access logs working
✓ API key working
```

---

## Sign-Off

- [ ] All checklist items completed
- [ ] All tests passed
- [ ] Security verified
- [ ] Deployment successful
- [ ] Documentation updated
- [ ] Team notified

**Deployment Date**: ___________  
**Deployed By**: ___________  
**Verified By**: ___________  

---

**Document Version**: 1.0  
**Last Updated**: 2026-01-25
