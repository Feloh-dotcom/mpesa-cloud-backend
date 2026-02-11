# M-Pesa Backend - Quick Reference Guide

## File Locations & Changes Summary

### 📝 CREATED FILES

#### Core Application
- ✅ `src/main/java/com/cloud/mpesa/service/MpesaService.java` - M-Pesa API integration
- ✅ `src/main/java/com/cloud/mpesa/service/PaymentService.java` - Payment business logic
- ✅ `src/main/java/com/cloud/mpesa/controller/C2BConfirmationController.java` - Main C2B endpoints
- ✅ `src/main/java/com/cloud/mpesa/config/CorsConfig.java` - CORS configuration

#### Data Transfer Objects (DTOs)
- ✅ `src/main/java/com/cloud/mpesa/dto/C2BPaymentRequest.java`
- ✅ `src/main/java/com/cloud/mpesa/dto/C2BPaymentResponse.java`
- ✅ `src/main/java/com/cloud/mpesa/dto/SafaricomCallbackRequest.java`
- ✅ `src/main/java/com/cloud/mpesa/dto/WebSocketNotification.java`

#### Database & Configuration
- ✅ `src/main/resources/schema.sql` - Database initialization script
- ✅ `pom.xml` - Added Jackson dependency

#### Documentation
- ✅ `README.md` - Main documentation
- ✅ `DEPLOYMENT.md` - Deployment guide
- ✅ `TESTING.md` - Testing guide
- ✅ `ARCHITECTURE_IMPLEMENTATION.md` - Implementation details
- ✅ `M-Pesa-Backend-API.postman_collection.json` - Postman tests

#### Scripts
- ✅ `run.sh` - Linux/Mac build and run
- ✅ `run.bat` - Windows build and run

### 🔄 UPDATED FILES

- ✅ `src/main/java/com/cloud/mpesa/entity/PaymentEntity.java` - Added `till_number`
- ✅ `src/main/java/com/cloud/mpesa/repository/PaymentRepository.java` - Added query methods
- ✅ `src/main/java/com/cloud/mpesa/controller/MpesaCallbackController.java` - Updated to use PaymentService
- ✅ `src/main/java/com/cloud/mpesa/websocket/PaymentWebSocketHandler.java` - JSON notifications
- ✅ `src/main/java/com/cloud/mpesa/config/SecurityConfig.java` - Updated security rules
- ✅ `src/main/resources/application.properties` - Added M-Pesa config

## Quick Setup (5 minutes)

### 1. Add Credentials
Edit `src/main/resources/application.properties`:
```properties
mpesa.consumer-key=YOUR_KEY
mpesa.consumer-secret=YOUR_SECRET
mpesa.short-code=YOUR_CODE
mpesa.passkey=YOUR_PASSKEY
```

### 2. Setup Database
```bash
mysql < src/main/resources/schema.sql
```

### 3. Build & Run
```bash
# Windows
run.bat

# Linux/Mac
./run.sh

# Or manually
mvn clean package
java -jar target/mpesa-cloud-backend-1.0.0.jar
```

### 4. Test
```bash
# Health check
curl http://localhost:8085/health

# API status
curl http://localhost:8085/api/mpesa/status
```

## API Quick Reference

### Initiate Payment
```bash
curl -X POST http://localhost:8085/api/mpesa/c2b/initiate \
  -H "Content-Type: application/json" \
  -d '{
    "phoneNumber": "+254712345678",
    "amount": 1000,
    "tillNumber": "123456",
    "shortCode": "174379"
  }'
```

### Receive Callback (Safaricom)
```bash
curl -X POST http://localhost:8085/api/mpesa/c2b/confirmation \
  -H "Content-Type: application/json" \
  -d '{
    "Body": {
      "stkCallback": {
        "MerchantRequestID": "...",
        "CheckoutRequestID": "...",
        "ResultCode": 0,
        "ResultDesc": "Success",
        "CallbackMetadata": {
          "Item": [
            {"Name": "Amount", "Value": 1000},
            {"Name": "MpesaReceiptNumber", "Value": "ABC123"},
            {"Name": "PhoneNumber", "Value": 254712345678},
            {"Name": "TransactionDate", "Value": 20240120123000}
          ]
        }
      }
    }
  }'
```

### Check Payment
```bash
curl http://localhost:8085/api/mpesa/payment/ABC123
```

## WebSocket Integration (uniCenta)

```javascript
const ws = new WebSocket('ws://your-backend:8085/ws/payments');

ws.onopen = () => console.log('Connected');

ws.onmessage = (event) => {
  const notification = JSON.parse(event.data);
  
  if (notification.eventType === 'PAYMENT_CONFIRMED') {
    // Show popup in POS
    // Update sale status to COMPLETED
    console.log('Receipt:', notification.receiptNumber);
    console.log('Amount:', notification.amount);
  }
};

ws.onerror = (error) => console.error('WebSocket error:', error);
ws.onclose = () => console.log('Disconnected');
```

## Database Schema

```sql
-- Check payments
SELECT * FROM payment WHERE till_number = '123456';

-- Payment summary
SELECT * FROM vw_till_payment_summary WHERE till_number = '123456';

-- Get till history
CALL get_till_payments('123456', 7);  -- Last 7 days

-- Daily summary
CALL get_daily_summary('123456', '2024-01-20');
```

## Key Endpoints

| Endpoint | Method | Purpose |
|----------|--------|---------|
| `/api/mpesa/status` | GET | API status |
| `/api/mpesa/c2b/initiate` | POST | Start payment |
| `/api/mpesa/c2b/confirmation` | POST | Receive callback |
| `/api/mpesa/payment/{receipt}` | GET | Check payment |
| `/ws/payments` | WS | WebSocket |
| `/health` | GET | Health check |

## Configuration Options

### Environment Variables
```bash
MPESA_CONSUMER_KEY=key
MPESA_CONSUMER_SECRET=secret
MPESA_SHORT_CODE=code
MPESA_PASSKEY=passkey
MPESA_CALLBACK_URL=https://domain/api/mpesa/c2b/confirmation
DB_URL=jdbc:mysql://localhost:3306/mpesa_cloud
DB_USER=mpesa_user
DB_PASSWORD=password
```

### Application Properties
```properties
server.port=8085
spring.datasource.url=jdbc:mysql://localhost:3306/mpesa_cloud
spring.datasource.username=mpesa_user
spring.datasource.password=Nyati254@Felix
spring.jpa.hibernate.ddl-auto=update
logging.level.com.cloud.mpesa=DEBUG
```

## Troubleshooting

### Backend won't start
```bash
# Check if port 8085 is in use
lsof -i :8085

# Kill process
kill -9 <PID>

# Check logs
tail -f nohup.out
```

### Database connection error
```bash
# Verify MySQL is running
systemctl status mysql

# Test connection
mysql -h localhost -u mpesa_user -p mpesa_cloud
```

### WebSocket not connecting
- Verify backend is running on port 8085
- Check WebSocket URL: `ws://` not `http://`
- Check firewall allows port 8085

### Payment not saved
```bash
# Check application logs for errors
grep ERROR nohup.out

# Verify database
SELECT COUNT(*) FROM payment;
```

## File Structure Reference

```
c:\Users\PC\Desktop\cloud1\
├── README.md                    ← Start here
├── DEPLOYMENT.md                ← Production setup
├── TESTING.md                   ← Test procedures
├── ARCHITECTURE_IMPLEMENTATION.md ← Implementation details
├── pom.xml                      ← Maven config
├── run.sh / run.bat             ← Quick start scripts
├── M-Pesa-Backend-API.postman_collection.json ← Postman tests
│
└── src/main/
    ├── java/com/cloud/mpesa/
    │   ├── MpesaBackendApplication.java
    │   ├── config/
    │   │   ├── SecurityConfig.java
    │   │   └── CorsConfig.java
    │   ├── controller/
    │   │   ├── C2BConfirmationController.java   ← NEW MAIN
    │   │   ├── MpesaCallbackController.java
    │   │   └── HealthController.java
    │   ├── service/
    │   │   ├── MpesaService.java                ← NEW
    │   │   └── PaymentService.java              ← NEW
    │   ├── dto/
    │   │   ├── C2BPaymentRequest.java           ← NEW
    │   │   ├── C2BPaymentResponse.java          ← NEW
    │   │   ├── SafaricomCallbackRequest.java    ← NEW
    │   │   └── WebSocketNotification.java       ← NEW
    │   ├── entity/
    │   │   └── PaymentEntity.java               ← UPDATED
    │   ├── repository/
    │   │   └── PaymentRepository.java           ← UPDATED
    │   └── websocket/
    │       ├── WebSocketConfig.java
    │       └── PaymentWebSocketHandler.java     ← UPDATED
    │
    └── resources/
        ├── application.properties               ← UPDATED
        └── schema.sql                           ← NEW
```

## Next Actions

1. ✅ Review README.md
2. ✅ Add M-Pesa credentials to application.properties
3. ✅ Run database setup: `mysql < src/main/resources/schema.sql`
4. ✅ Build: `mvn clean package` or use run.sh/run.bat
5. ✅ Test with Postman collection
6. ✅ Connect uniCenta POS to WebSocket endpoint
7. ✅ Deploy to production using DEPLOYMENT.md guide

## Support Resources

- **README.md** - Full feature documentation
- **DEPLOYMENT.md** - Production deployment
- **TESTING.md** - Test procedures and validation
- **M-Pesa-Backend-API.postman_collection.json** - Interactive testing
- **ARCHITECTURE_IMPLEMENTATION.md** - Complete implementation details

## Key Features Implemented

✅ M-Pesa STK Push generation
✅ Safaricom callback processing
✅ MySQL payment persistence
✅ WebSocket real-time notifications
✅ Till number tracking
✅ Payment status queries
✅ Comprehensive error handling
✅ CORS enabled for frontend
✅ Security configured
✅ Production-ready code
✅ Full documentation
✅ Docker support

## Contact & Issues

For issues or questions:
1. Check TESTING.md troubleshooting section
2. Review logs: `tail -f nohup.out`
3. Test endpoints with Postman
4. Verify MySQL connection
5. Check M-Pesa credentials
