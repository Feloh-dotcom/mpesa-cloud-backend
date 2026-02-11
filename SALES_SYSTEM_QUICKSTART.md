# Sales System - Quick Start Guide

## 🚀 Getting Started in 5 Minutes

### Prerequisites
- Java 17+
- MySQL 8.0+
- Maven 3.6+

### Step 1: Database Setup
```bash
# Login to MySQL
mysql -u root -p

# Run initialization script
mysql -u root -p < src/main/resources/schema.sql
```

### Step 2: Update Configuration
Edit `src/main/resources/application.properties`:
```properties
# Database credentials
spring.datasource.url=jdbc:mysql://localhost:3306/mpesa_cloud?useSSL=false
spring.datasource.username=mpesa_user
spring.datasource.password=YOUR_PASSWORD

# JWT Secret (change this!)
jwt.secret=generate-a-strong-secret-key-at-least-32-characters-long
jwt.expiration=86400000
```

### Step 3: Initialize Default Users
```bash
# Connect to database
mysql -u mpesa_user -p mpesa_cloud

# Run user initialization
source src/main/resources/init-users.sql
```

Default Test Credentials:
- **Username**: admin
- **Password**: admin@123
- **Role**: ADMIN

### Step 4: Build & Run
```bash
# Build
mvn clean package

# Run
java -jar target/mpesa-cloud-backend-1.0.0.jar
```

Server starts on: `http://localhost:8085`

### Step 5: Access Dashboard
1. Open browser: `http://localhost:8085/dashboard`
2. Login with: admin / admin@123
3. View real-time sales!

---

## 📝 Test the APIs

### 1. Login and Get JWT Token
```bash
curl -X POST http://localhost:8085/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "admin@123"
  }'

# Save the token from response
TOKEN="eyJhbGciOiJIUzUxMiJ9..."
```

### 2. Send a Test Sale from POS
```bash
curl -X POST http://localhost:8085/api/sales/receive \
  -H "Content-Type: application/json" \
  -u "unicenta:unicenta123" \
  -d '{
    "saleId": "TEST-SALE-001",
    "totalAmount": 5000,
    "itemsCount": 3,
    "paymentMethod": "CASH",
    "customerName": "Test Customer",
    "phoneNumber": "254712345678",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001"
  }'
```

### 3. Get Today's Sales
```bash
TOKEN="your_jwt_token_here"

curl -X GET http://localhost:8085/api/dashboard/today \
  -H "Authorization: Bearer $TOKEN"
```

### 4. Get Dashboard Summary
```bash
curl -X GET http://localhost:8085/api/dashboard/summary \
  -H "Authorization: Bearer $TOKEN"
```

---

## 🔌 WebSocket Real-Time Connection

### Test with WebSocket Client
```javascript
// Open browser console and run:
const ws = new WebSocket('ws://localhost:8085/ws/dashboard');

ws.onopen = () => console.log('Connected to dashboard');

ws.onmessage = (event) => {
    const msg = JSON.parse(event.data);
    console.log('Received:', msg);
};

ws.onerror = (err) => console.error('Error:', err);

ws.onclose = () => console.log('Disconnected');
```

Send a sale from POS -> You'll see instant update in WebSocket message!

---

## 📂 Project Structure

```
cloud1/
├── src/main/java/com/cloud/mpesa/
│   ├── MpesaBackendApplication.java
│   ├── controller/
│   │   ├── AuthController.java           ← Login endpoint
│   │   ├── SalesController.java          ← POS sales receiver
│   │   └── DashboardController.java      ← Dashboard APIs (JWT)
│   ├── service/
│   │   ├── AuthService.java              ← Authentication logic
│   │   └── SalesService.java             ← Sales business logic
│   ├── entity/
│   │   ├── UserEntity.java               ← User model
│   │   └── SalesEntity.java              ← Sale model
│   ├── repository/
│   │   ├── UserRepository.java
│   │   └── SalesRepository.java
│   ├── config/
│   │   ├── SecurityConfig.java           ← JWT + Spring Security
│   │   ├── JwtAuthenticationFilter.java  ← JWT filter
│   │   └── CorsConfig.java
│   ├── util/
│   │   └── JwtTokenProvider.java         ← JWT token generation
│   └── websocket/
│       ├── SalesWebSocketHandler.java    ← Real-time broadcaster
│       └── WebSocketConfig.java
├── src/main/resources/
│   ├── static/
│   │   ├── dashboard.html                ← Web UI
│   │   ├── dashboard.css                 ← Styling
│   │   └── dashboard.js                  ← Frontend logic
│   ├── application.properties            ← Configuration
│   ├── schema.sql                        ← Database schema
│   └── init-users.sql                    ← Default users
├── pom.xml                               ← Dependencies
└── README.md
```

---

## 🔐 Security Features

✅ JWT Token-Based Authentication  
✅ Bcrypt Password Hashing  
✅ Account Lockout (5 failed attempts)  
✅ CORS Support (configurable)  
✅ HTTPS Ready  
✅ Role-Based Access Control (ADMIN, DEVELOPER, POS)  
✅ WebSocket Authorization  

---

## 🎯 Common Tasks

### Add New Dashboard User
```sql
-- Generate Bcrypt hash using online tool or code
-- For password "mypassword" -> hash it

INSERT INTO users (username, password, full_name, email, role, is_active) VALUES (
  'newuser',
  '$2a$10/...',  -- Bcrypt hash
  'New User Name',
  'newuser@example.com',
  'DEVELOPER',
  true
);
```

### View All Sales
```bash
curl -X GET "http://localhost:8085/api/dashboard/today" \
  -H "Authorization: Bearer TOKEN"
```

### Get Sales by Date Range
```bash
curl -X GET "http://localhost:8085/api/dashboard/range?startDate=2024-01-01&endDate=2024-01-31" \
  -H "Authorization: Bearer TOKEN"
```

### Monitor Real-Time Updates
Open `http://localhost:8085/dashboard` in browser and watch sales appear as they're sent from POS!

---

## 🐛 Troubleshooting

**Problem**: "Cannot connect to database"
- Solution: Verify MySQL is running, check credentials in application.properties

**Problem**: "Login fails"
- Solution: Run init-users.sql to create default users

**Problem**: "WebSocket won't connect"
- Solution: Check firewall allows port 8085, ensure backend is running

**Problem**: "JWT token expired"
- Solution: Login again to get new token, check jwt.expiration setting

---

## 📊 Monitoring

Check Application Health:
```bash
curl http://localhost:8085/actuator/health
```

Check Sales API Health:
```bash
curl http://localhost:8085/api/sales/health
```

Check Dashboard API Health:
```bash
curl http://localhost:8085/api/dashboard/health
```

---

## 🚀 Production Deployment

1. **Change JWT Secret**:
   ```properties
   jwt.secret=generate-cryptographically-secure-random-key-here
   ```

2. **Enable HTTPS**:
   ```properties
   server.ssl.key-store=classpath:keystore.jks
   server.ssl.key-store-password=YOUR_PASSWORD
   ```

3. **Update Database Connection**:
   ```properties
   spring.datasource.url=jdbc:mysql://prod-db-server:3306/mpesa_cloud
   ```

4. **Enable SQL Logging in Prod** (optional):
   ```properties
   spring.jpa.show-sql=false
   ```

5. **Run with Environment Variables**:
   ```bash
   java -jar mpesa-cloud-backend-1.0.0.jar \
     --spring.datasource.username=$DB_USER \
     --spring.datasource.password=$DB_PASS \
     --jwt.secret=$JWT_SECRET
   ```

---

## 📞 Support

For issues or questions:
1. Check logs: `tail -f spring.log`
2. Review configuration: `application.properties`
3. Test endpoints with curl/Postman
4. Check database: `mysql -u mpesa_user -p mpesa_cloud`

---

**Version**: 1.0.0  
**Last Updated**: January 2026  
**Status**: Production Ready ✅
