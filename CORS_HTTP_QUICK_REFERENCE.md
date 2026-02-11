# Quick Reference: CORS & HTTP Configuration

## Configuration Status

✅ **CORS** - POS network enabled  
✅ **HTTP** - 200 concurrent connections supported  
✅ **Logging** - All requests tracked  
✅ **Database** - 30 connection pool  
✅ **Production** - HTTP/2 enabled  

---

## Key Files

| File | Purpose | Key Setting |
|------|---------|-------------|
| [CorsConfig.java](src/main/java/com/cloud/mpesa/config/CorsConfig.java) | CORS patterns | `allowedOriginPatterns()` with regex |
| [application.properties](src/main/resources/application.properties) | Server config | `server.tomcat.threads.max=200` |
| [application-prod.yml](src/main/resources/application-prod.yml) | Production config | HTTP/2, graceful shutdown |
| [HttpClientConfig.java](src/main/java/com/cloud/mpesa/config/HttpClientConfig.java) | Connection pooling | 2000 max, 200 per route |
| [RequestLoggingConfig.java](src/main/java/com/cloud/mpesa/config/RequestLoggingConfig.java) | Request logging | Intercepts all HTTP requests |
| [logback-spring.xml](src/main/resources/logback-spring.xml) | Log config | Separate files, rotation, compression |

---

## CORS - POS Network Access

### Allowed Networks

```
✅ 192.168.0.0 - 192.168.255.255    (Most POS networks)
✅ 10.0.0.0 - 10.255.255.255        (Class A private)
✅ 172.16.0.0 - 172.31.255.255      (Class B private)
✅ localhost                         (Development)
✅ smarteq.shop                      (Production)
```

### Test CORS

```bash
# From POS terminal on 192.168.1.x:
curl -X POST http://192.168.1.100:8085/api/sales/receive \
  -H "Authorization: Bearer TOKEN" \
  -d '{"saleId":"S1","totalAmount":1000,"tillId":"T1"}'

# Expected: 201 Created
# With CORS headers in response
```

---

## Concurrency - Connection Limits

| Component | Setting | Value |
|-----------|---------|-------|
| HTTP Threads | `threads.max` | 200 |
| HTTP Queue | `accept-count` | 100 |
| TCP Connections | `max-connections` | 2000 |
| DB Pool | `hikari.max` | 30 |
| DB Min | `hikari.min-idle` | 10 |

### Capacity

```
Can handle:
- 200 simultaneous POS terminals
- ~10 requests per terminal before queuing
- Total 2000 TCP connections
```

---

## Request Logging - View Logs

### Real-time Monitoring

```bash
# All requests
tail -f logs/requests.log

# Only errors
tail -f logs/errors.log

# Only database
tail -f logs/database.log

# Only audit/security
tail -f logs/audit.log
```

### Search Examples

```bash
# All requests from POS terminal
grep "192.168.1.100" logs/requests.log

# All failed requests (4xx/5xx)
grep "Status: [45][0-9][0-9]" logs/requests.log

# All slow requests (>1000ms)
grep "SLOW REQUEST" logs/requests.log

# All requests in last 10 minutes
grep "$(date -d '10 minutes ago' +%H:%M:)" logs/requests.log

# Count requests by status
grep "Status:" logs/requests.log | cut -d: -f2 | sort | uniq -c
```

### Log Format

```
✅ Success:  ✅ RESPONSE | Status: 201 | Method: POST | Path: /api/sales/receive | IP: 192.168.1.100 | Duration: 45ms
❌ Error:   ⚠️ RESPONSE | Status: 400 | Method: POST | Path: /api/sales/receive | IP: 192.168.1.100 | Duration: 12ms
🚨 POS Error: 🚨 POS TERMINAL ERROR | IP: 192.168.1.100 | Status: 500
⏱️ Slow:    ⏱️ SLOW REQUEST | Duration: 1234ms | Path: /api/sales | IP: 192.168.1.100
```

---

## Troubleshooting

### CORS Error: "Cross-Origin Request Blocked"

**Cause**: POS terminal IP not in allowed range

**Solution**:
```properties
# Check IP is in valid range:
✅ 192.168.x.x
✅ 10.x.x.x
✅ 172.16-31.x.x
❌ 172.32.x.x (outside range - NOT allowed)
```

**Verify**:
```bash
grep "allowedOriginPatterns" src/main/java/com/cloud/mpesa/config/CorsConfig.java
```

### Slow Requests

**Check logs**:
```bash
tail -f logs/requests.log | grep "SLOW REQUEST"
tail -f logs/database.log  # Check database queries
```

**Causes**:
- Database query slow (check database.log)
- Thread pool exhausted (increase threads)
- Network latency (check POS terminal connection)

**Fix**:
```properties
# Increase if many slow requests:
server.tomcat.threads.max=300
spring.datasource.hikari.maximum-pool-size=40
```

### Connection Timeout

**Check**:
```bash
grep "timeout\|Timeout\|TIMEOUT" logs/app.log
```

**Causes**:
- Database connection pool exhausted
- Network timeout
- Server overloaded

**Fix**:
```properties
# Increase timeouts:
server.tomcat.connection-timeout=120000  # 2 minutes
spring.datasource.hikari.connection-timeout=60000
```

### Out of Disk Space

**Check logs**:
```bash
du -sh logs/
ls -lh logs/
```

**Causes**:
- Logs growing too fast
- Rotation not working
- Compression disabled

**Fix**:
1. Reduce retention period:
   ```xml
   <maxHistory>7</maxHistory>  <!-- 7 days instead of 30 -->
   ```

2. Reduce max file size:
   ```xml
   <maxFileSize>20MB</maxFileSize>  <!-- Rotate more often -->
   ```

3. Manually compress:
   ```bash
   gzip logs/*.log
   ```

---

## Deployment Checklist

- [ ] Backup current application
- [ ] Compile: `mvn clean package`
- [ ] Stop old instance
- [ ] Deploy new JAR
- [ ] Start with prod profile: `--spring.profiles.active=prod`
- [ ] Verify startup: `tail logs/app.log`
- [ ] Check CORS: `curl http://192.168.1.x:8085/health`
- [ ] Monitor requests: `tail logs/requests.log`
- [ ] Check for errors: `grep ERROR logs/app.log`

---

## Performance Settings

### For 100 POS Terminals

```properties
server.tomcat.threads.max=200        ✅ Optimal
server.tomcat.max-connections=2000   ✅ Optimal
spring.datasource.hikari.maximum-pool-size=30  ✅ Optimal
```

### For 500 POS Terminals

```properties
server.tomcat.threads.max=500        # Increase
server.tomcat.max-connections=5000   # Increase
spring.datasource.hikari.maximum-pool-size=50  # Increase
```

### For Slow Network

```properties
server.tomcat.connection-timeout=120000    # 2 minutes
spring.datasource.hikari.connection-timeout=60000  # 1 minute
```

### For Limited RAM

```properties
server.tomcat.threads.max=100        # Reduce
server.tomcat.max-connections=1000   # Reduce
spring.datasource.hikari.maximum-pool-size=15  # Reduce
```

---

## Monitoring Commands

```bash
# Check if running
lsof -i :8085

# Kill if needed
kill -9 $(lsof -t -i:8085)

# Check disk usage
du -sh logs/

# Check thread count
ps -eL | grep java | wc -l

# View recent requests
tail -20 logs/requests.log

# Count by HTTP status
grep "Status:" logs/requests.log | sort | uniq -c | sort -rn

# Find slowest requests
grep "Duration:" logs/requests.log | sort -t: -k8 -rn | head -10
```

---

## Log Files

| File | Size | Retention | Purpose |
|------|------|-----------|---------|
| app.log | 50MB | 30 days | Main application log |
| requests.log | 50MB | 30 days | All HTTP requests |
| errors.log | 50MB | 60 days | Only errors |
| database.log | 50MB | 30 days | Database queries |
| audit.log | 50MB | 90 days | Security audit |

**Total Disk Usage**: ~500MB-1GB depending on traffic

---

## Network Access

### POS Terminal → Backend

```
POS (192.168.1.x) 
  ↓ (CORS check)
Backend (0.0.0.0:8085)
  ↓ (CORS header check)
Response allowed ✅
```

### Local Development

```
localhost:3000 ✅
127.0.0.1:8080 ✅
localhost:8080 ✅
```

### Production

```
smarteq.shop ✅
www.smarteq.shop ✅
```

---

## Server Information

```bash
# Check listening port
netstat -tlnp | grep 8085
# or
lsof -i :8085

# Check thread count
ps aux | grep java
ps -eL | grep java | wc -l

# Check database connections
# (varies by database)
```

---

## Common Issues & Fixes

| Issue | Log to Check | Fix |
|-------|--------------|-----|
| CORS blocked | requests.log | Check POS IP in allowed range |
| Slow requests | requests.log, database.log | Increase thread pool |
| Timeout error | app.log | Increase connection timeout |
| Database error | database.log | Check DB connection |
| Disk full | du -sh logs/ | Increase rotation frequency |
| Memory leak | ps aux | Check for hung connections |

---

## Production Deployment

### Environment Variables Required

```bash
DATABASE_URL=jdbc:mysql://host:3306/db
DB_USER=username
DB_PASSWORD=password
JWT_SECRET=base64-encoded-32-bytes
SPRING_PROFILES_ACTIVE=prod
```

### Start Command

```bash
java -jar mpesa-cloud-backend-1.0.0.jar \
  --spring.profiles.active=prod \
  --DATABASE_URL=... \
  --DB_USER=... \
  --DB_PASSWORD=... \
  --JWT_SECRET=...
```

### Verify Startup

```bash
tail logs/app.log | grep -E "Started|ERROR|WARN"
curl http://localhost:8085/health
```

---

## Summary

✅ **CORS** - Works with POS network (192.168.x.x, 10.x.x.x, 172.16-31.x.x)  
✅ **Concurrency** - Supports 200 concurrent requests, 2000 connections  
✅ **Logging** - All requests logged to logs/requests.log  
✅ **Database** - 30 connection pool for concurrent queries  
✅ **Production** - HTTP/2, graceful shutdown, compression enabled  

**Ready for Deployment** ✅

---

**Last Updated**: January 25, 2026
