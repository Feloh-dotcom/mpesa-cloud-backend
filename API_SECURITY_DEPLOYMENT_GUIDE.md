# API Security Deployment Guide

## Overview

This guide walks through deploying the M-Pesa Cloud Backend with comprehensive security enabled.

---

## Pre-Deployment Checklist

- [ ] Java 17+ installed
- [ ] Maven 3.8+ installed
- [ ] MySQL 8.0+ running
- [ ] OpenSSL installed (for certificate generation)
- [ ] Firewall rules configured
- [ ] Domain name configured (e.g., smarteq.shop)

---

## Step 1: Generate SSL/TLS Certificate

### Option A: Self-Signed (Development/Testing)

```bash
# Generate PKCS12 keystore
keytool -genkey \
  -alias mpesa \
  -storetype PKCS12 \
  -keyalg RSA \
  -keysize 2048 \
  -keystore keystore.p12 \
  -validity 365 \
  -storepass MySecurePassword123

# When prompted, use:
# First/Last Name: smarteq.shop (or your domain)
# Organizational Unit: IT
# Organization: Your Company
# City: Nairobi
# State: Nairobi
# Country: KE
# Common Name: smarteq.shop

# Move to resources directory
mv keystore.p12 src/main/resources/
```

### Option B: Let's Encrypt (Production Recommended)

```bash
# Install Certbot
sudo apt-get install certbot python3-certbot-nginx

# Generate certificate
sudo certbot certonly \
  --standalone \
  -d smarteq.shop \
  -d www.smarteq.shop

# Convert to PKCS12
sudo openssl pkcs12 -export \
  -in /etc/letsencrypt/live/smarteq.shop/fullchain.pem \
  -inkey /etc/letsencrypt/live/smarteq.shop/privkey.pem \
  -out /tmp/keystore.p12 \
  -name mpesa \
  -passout pass:MySecurePassword123

# Copy to application
sudo cp /tmp/keystore.p12 /opt/mpesa/
sudo chown app:app /opt/mpesa/keystore.p12
chmod 400 /opt/mpesa/keystore.p12
```

---

## Step 2: Configure Environment Variables

Create a `.env` file with production settings:

```bash
# JWT Security
JWT_SECRET="your-very-strong-secret-key-minimum-32-characters-recommended-64"
JWT_EXPIRATION=86400000

# SSL/TLS Configuration
SSL_KEYSTORE_PATH="/opt/mpesa/keystore.p12"
SSL_KEYSTORE_PASSWORD="MySecurePassword123"

# API Authentication
API_KEYS_ENABLED=true

# Rate Limiting
RATELIMIT_ENABLED=true
RATELIMIT_POS_REQUESTS_PER_MINUTE=120
RATELIMIT_POS_REQUESTS_PER_SECOND=5

# Access Logging
ACCESS_LOG_ENABLED=true

# Database
DATABASE_URL="jdbc:mysql://localhost:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC"
DB_USER="mpesa_user"
DB_PASSWORD="secure_db_password"

# Server
SERVER_PORT=8085
```

### Load Environment Variables

```bash
# Option 1: Export in shell
set -a
source .env
set +a

# Option 2: Docker environment file
cat .env | docker run --env-file /dev/stdin ...

# Option 3: Systemd service
# See Step 4 below
```

---

## Step 3: Build Application

```bash
# Build with Maven
mvn clean package -DskipTests

# Verify JAR was created
ls -lah target/mpesa-cloud-backend-1.0.0.jar

# Size should be ~50-80 MB
```

---

## Step 4: Create Systemd Service

Create `/etc/systemd/system/mpesa-backend.service`:

```ini
[Unit]
Description=M-Pesa Cloud Backend API
After=network.target mysql.service
Wants=network-online.target

[Service]
Type=simple
User=app
Group=app
WorkingDirectory=/opt/mpesa

# Load environment variables
EnvironmentFile=/opt/mpesa/.env

# Start command
ExecStart=/usr/bin/java -jar /opt/mpesa/mpesa-cloud-backend-1.0.0.jar \
  --spring.datasource.url=${DATABASE_URL} \
  --spring.datasource.username=${DB_USER} \
  --spring.datasource.password=${DB_PASSWORD} \
  --jwt.secret=${JWT_SECRET} \
  --server.ssl.key-store=${SSL_KEYSTORE_PATH} \
  --server.ssl.key-store-password=${SSL_KEYSTORE_PASSWORD}

# Restart policy
Restart=always
RestartSec=30
StartLimitInterval=300
StartLimitBurst=5

# Resource limits
MemoryMax=2G
CPUQuota=80%

# Logging
StandardOutput=journal
StandardError=journal
SyslogIdentifier=mpesa-backend

[Install]
WantedBy=multi-user.target
```

### Enable Service

```bash
# Copy JAR to production directory
sudo mkdir -p /opt/mpesa
sudo cp target/mpesa-cloud-backend-1.0.0.jar /opt/mpesa/
sudo cp .env /opt/mpesa/
sudo cp src/main/resources/keystore.p12 /opt/mpesa/
sudo chown -R app:app /opt/mpesa
chmod 600 /opt/mpesa/.env

# Create logs directory
sudo mkdir -p /opt/mpesa/logs
sudo chown app:app /opt/mpesa/logs
chmod 755 /opt/mpesa/logs

# Enable and start service
sudo systemctl daemon-reload
sudo systemctl enable mpesa-backend.service
sudo systemctl start mpesa-backend.service

# Verify running
sudo systemctl status mpesa-backend.service
```

---

## Step 5: Configure Firewall

```bash
# UFW (Ubuntu)
sudo ufw allow 8085/tcp  # HTTPS port
sudo ufw allow 3306/tcp  # MySQL (from localhost only)
sudo ufw allow 80/tcp    # HTTP (optional, redirect to HTTPS)
sudo ufw allow 443/tcp   # HTTPS (if reverse proxy)

# Or restrict to specific IP ranges (POS network)
sudo ufw allow from 192.168.1.0/24 to any port 8085
```

---

## Step 6: Register POS Terminal API Keys

```bash
# Access admin interface or use API
curl -X POST https://smarteq.shop/admin/api-keys/register \
  -H "Authorization: Bearer $ADMIN_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "terminalId": "TERM-001",
    "tillId": "TILL-001",
    "description": "Desktop POS Terminal 1"
  }'

# Response:
{
  "status": "SUCCESS",
  "data": {
    "apiKey": "TERM-001-KEY-abc123def456ghi789",
    "terminalId": "TERM-001",
    "createdAt": "2026-01-25T14:30:00"
  }
}
```

Distribute API keys securely to POS terminals:
- Email encrypted API keys
- Use secure file transfer (SFTP)
- Never store in code repositories

---

## Step 7: Test Security

### Test HTTPS Connection
```bash
curl -v https://smarteq.shop/api/health/status

# Should show:
# * Connected to smarteq.shop (IP) port 8085 (#0)
# * TLSv1.3 (IN), TLS handshake, Certificate (11):
# * Certificate is valid (green)
```

### Test JWT Authentication
```bash
# Login to get token
curl -X POST https://smarteq.shop/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "admin_password"
  }'

# Use token for authenticated request
TOKEN="eyJhbGciOiJIUzI1NiI..."
curl -H "Authorization: Bearer $TOKEN" \
  https://smarteq.shop/api/sales/all
```

### Test API Key Authentication
```bash
curl -X POST https://smarteq.shop/api/sales/receive \
  -H "X-API-Key: TERM-001-KEY-abc123" \
  -H "X-Terminal-ID: TERM-001" \
  -H "Content-Type: application/json" \
  -d '{
    "saleId": "TEST-001",
    "totalAmount": 1000,
    "itemsCount": 1,
    "paymentMethod": "CASH",
    "tillId": "TILL-001"
  }'

# Should return 201 Created
```

### Test Rate Limiting
```bash
# Send 10 rapid requests
for i in {1..10}; do
  curl -X POST https://smarteq.shop/api/sales/receive \
    -H "X-API-Key: TERM-001-KEY-abc123" \
    -H "X-Terminal-ID: TERM-001" \
    -H "Content-Type: application/json" \
    -d '{"saleId":"TEST-'$i'","totalAmount":1000,"tillId":"TILL-001"}' \
    -w "Status: %{http_code}\n" \
    -o /dev/null
done

# Last few should show 429 (Too Many Requests)
```

### Check Access Logs
```bash
tail -100 /opt/mpesa/logs/access-audit.log

# Should show requests with status, duration, client IP
```

---

## Step 8: Configure HTTPS Reverse Proxy (Optional)

If using Nginx as reverse proxy:

```nginx
# /etc/nginx/sites-available/smarteq.shop
server {
    listen 443 ssl http2;
    server_name smarteq.shop;

    # SSL certificates from Let's Encrypt
    ssl_certificate /etc/letsencrypt/live/smarteq.shop/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/smarteq.shop/privkey.pem;

    # Security headers
    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-XSS-Protection "1; mode=block" always;

    # Reverse proxy to backend
    location / {
        proxy_pass https://localhost:8085;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        # WebSocket support
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        
        # Timeouts
        proxy_connect_timeout 60s;
        proxy_send_timeout 60s;
        proxy_read_timeout 60s;
    }
}

# Redirect HTTP to HTTPS
server {
    listen 80;
    server_name smarteq.shop;
    return 301 https://$server_name$request_uri;
}
```

Enable and reload:
```bash
sudo ln -s /etc/nginx/sites-available/smarteq.shop \
  /etc/nginx/sites-enabled/smarteq.shop
sudo nginx -t
sudo systemctl reload nginx
```

---

## Step 9: Monitoring & Maintenance

### Monitor Application Health
```bash
# Check service status
sudo systemctl status mpesa-backend.service

# View recent logs
sudo journalctl -u mpesa-backend.service -n 100 -f

# Check resource usage
ps aux | grep mpesa-cloud-backend

# Monitor database connections
mysql -u root -p -e "SHOW PROCESSLIST;"
```

### Rotate Logs
```bash
# Logs are automatically rotated by Spring Boot
# Check logs directory
ls -lah /opt/mpesa/logs/

# Manual cleanup of old logs (>30 days)
find /opt/mpesa/logs -name "*.log" -mtime +30 -delete
```

### Certificate Renewal
```bash
# Let's Encrypt auto-renewal (runs daily)
sudo certbot renew --quiet

# Manual renewal if needed
sudo certbot certonly --force-renewal -d smarteq.shop

# Regenerate PKCS12
sudo openssl pkcs12 -export \
  -in /etc/letsencrypt/live/smarteq.shop/fullchain.pem \
  -inkey /etc/letsencrypt/live/smarteq.shop/privkey.pem \
  -out /opt/mpesa/keystore.p12 \
  -name mpesa \
  -passout pass:$SSL_KEYSTORE_PASSWORD

# Restart application to load new cert
sudo systemctl restart mpesa-backend.service
```

---

## Step 10: Performance Tuning

### JVM Heap Size
```bash
# For 8GB server
export JAVA_OPTS="-Xms2g -Xmx4g"

# Add to systemd service:
# ExecStart=/usr/bin/java -Xms2g -Xmx4g -jar ...
```

### Database Connection Pool
```properties
# In application.properties
spring.datasource.hikari.maximum-pool-size=50
spring.datasource.hikari.minimum-idle=10
spring.datasource.hikari.idle-timeout=300000
```

### Thread Pool
```properties
server.tomcat.threads.max=300
server.tomcat.threads.min-spare=20
server.tomcat.max-connections=3000
```

---

## Troubleshooting

### SSL Certificate Error
```bash
# Check certificate validity
sudo keytool -list -v -keystore /opt/mpesa/keystore.p12 \
  -storepass MySecurePassword123

# Verify certificate matches domain
openssl x509 -text -noout -in /opt/mpesa/keystore.p12
```

### Rate Limiting Issues
```bash
# Check if rate limiting is enabled
grep "ratelimit.enabled" /opt/mpesa/.env

# Temporarily disable (testing only)
export RATELIMIT_ENABLED=false
sudo systemctl restart mpesa-backend.service
```

### Access Log Not Created
```bash
# Verify log directory permissions
ls -lad /opt/mpesa/logs/

# Create if missing
sudo mkdir -p /opt/mpesa/logs
sudo chown app:app /opt/mpesa/logs
chmod 755 /opt/mpesa/logs

# Check access-log configuration
grep "access-log.enabled" /opt/mpesa/.env
```

### High Memory Usage
```bash
# Check JVM heap size
ps aux | grep Xmx

# Reduce if needed (in systemd service)
# ExecStart=/usr/bin/java -Xms1g -Xmx2g -jar ...

# Reload and restart
sudo systemctl daemon-reload
sudo systemctl restart mpesa-backend.service
```

---

## Security Hardening Checklist

After deployment, verify:

- [ ] HTTPS enabled (curl returns 200 with valid cert)
- [ ] JWT tokens required for authenticated endpoints
- [ ] API keys distributed to terminals only
- [ ] Rate limiting active (test with rapid requests)
- [ ] Access logs being written
- [ ] No default credentials in code
- [ ] Database password changed from default
- [ ] Firewall blocks unnecessary ports
- [ ] SSH keys configured (no password login)
- [ ] Regular security log reviews scheduled

---

## Support & Troubleshooting

For issues:
1. Check logs: `sudo journalctl -u mpesa-backend.service -n 50`
2. Check access audit: `tail -f /opt/mpesa/logs/access-audit.log`
3. Test connectivity: `curl -v https://smarteq.shop/api/health/status`
4. Contact support: security@smarteq.shop

---

**Document Version**: 1.0  
**Last Updated**: 2026-01-25  
**Created**: 2026-01-25
