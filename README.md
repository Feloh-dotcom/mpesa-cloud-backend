# M-Pesa C2B Backend Integration with uniCenta POS

## Architecture Overview

```
Customer Phone → Till Number Payment
        ↓
Safaricom C2B API → HTTP POST (Confirmation)
        ↓
Spring Boot Backend → Save → MySQL
        ↓
Match Payment ↓
        ↓
WebSocket Event → uniCenta POS
        ↓
Popup Update → Sale Completed
```

## Project Structure

```
src/main/java/com/cloud/mpesa/
├── MpesaBackendApplication.java         # Spring Boot entry point
├── config/
│   └── SecurityConfig.java              # Security configuration & CORS
├── controller/
│   ├── C2BConfirmationController.java   # Main C2B payment endpoint
│   ├── MpesaCallbackController.java     # Legacy callback support
│   └── HealthController.java            # Health check endpoint
├── service/
│   ├── MpesaService.java               # M-Pesa API integration
│   └── PaymentService.java             # Payment business logic
├── dto/
│   ├── C2BPaymentRequest.java          # STK Push request DTO
│   ├── C2BPaymentResponse.java         # Response DTO
│   ├── SafaricomCallbackRequest.java   # Callback structure
│   └── WebSocketNotification.java      # WebSocket event DTO
├── entity/
│   └── PaymentEntity.java              # Database entity (JPA)
├── model/
│   └── Payment.java                    # Payment model
├── repository/
│   └── PaymentRepository.java          # Data access layer
└── websocket/
    ├── WebSocketConfig.java            # WebSocket configuration
    └── PaymentWebSocketHandler.java    # WebSocket message handler
```

## Key Features Implemented

### 1. **C2B STK Push Initiation** (`/api/mpesa/c2b/initiate`)
- Accept customer phone number, amount, and till number
- Generate M-Pesa STK Push request
- Customer receives prompt on phone to enter M-Pesa PIN
- Request validated with Jakarta Validation

### 2. **Safaricom C2B Confirmation Callback** (`/api/mpesa/c2b/confirmation`)
- Receives payment confirmation from Safaricom API
- Extracts M-Pesa receipt number, phone, amount, date
- Validates callback data integrity
- Saves payment to MySQL database with `till_number`
- Triggers WebSocket notification to uniCenta POS

### 3. **Payment Service Layer**
- Process and validate payments
- Save to MySQL with transaction support
- Match payments by receipt number or till number
- Track payment status (CONFIRMED, FAILED, PENDING)

### 4. **WebSocket Real-time Notifications**
- Broadcasting payment confirmations to all connected POS terminals
- JSON formatted messages for uniCenta integration
- Connection management with logging
- Graceful error handling

### 5. **Secure Configuration**
- CORS enabled for frontend communication
- Security endpoints properly configured
- All M-Pesa endpoints require no authentication (CORS permitted)
- WebSocket endpoints public access for POS terminals

## Configuration

### Required M-Pesa Credentials

Edit `src/main/resources/application.properties`:

```properties
mpesa.consumer-key=YOUR_CONSUMER_KEY
mpesa.consumer-secret=YOUR_CONSUMER_SECRET
mpesa.short-code=YOUR_BUSINESS_SHORT_CODE
mpesa.passkey=YOUR_M_PESA_PASSKEY
mpesa.base-url=https://sandbox.safaricom.co.ke  # or production URL
mpesa.callback-url=https://your-domain.com/api/mpesa/c2b/confirmation
```

### Database Configuration

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/mpesa_cloud
spring.datasource.username=mpesa_user
spring.datasource.password=Nyati254@Felix
```

### Create MySQL Database

```sql
CREATE DATABASE mpesa_cloud;
CREATE USER 'mpesa_user'@'localhost' IDENTIFIED BY 'Nyati254@Felix';
GRANT ALL PRIVILEGES ON mpesa_cloud.* TO 'mpesa_user'@'localhost';
FLUSH PRIVILEGES;
```

The application will auto-create the `payment` table via Hibernate DDL.

## API Endpoints

### 1. Initiate C2B Payment
```
POST /api/mpesa/c2b/initiate
Content-Type: application/json

{
  "phoneNumber": "+254712345678",
  "amount": 1000,
  "tillNumber": "123456",
  "shortCode": "174379"
}

Response:
{
  "status": "SUCCESS",
  "message": "STK Push initiated. Customer will receive a prompt...",
  "receiptNumber": null,
  "transactionId": "uuid-here"
}
```

### 2. Receive C2B Confirmation (Safaricom Callback)
```
POST /api/mpesa/c2b/confirmation
Content-Type: application/json

{
  "Body": {
    "stkCallback": {
      "MerchantRequestID": "...",
      "CheckoutRequestID": "...",
      "ResultCode": 0,
      "ResultDesc": "The service request has been accepted...",
      "CallbackMetadata": {
        "Item": [
          { "Name": "Amount", "Value": 1000 },
          { "Name": "MpesaReceiptNumber", "Value": "LHG31H500J6" },
          { "Name": "PhoneNumber", "Value": 254712345678 },
          { "Name": "TransactionDate", "Value": 20240120123000 }
        ]
      }
    }
  }
}

Response:
{
  "ResultCode": "0",
  "ResultDesc": "Confirmed"
}
```

### 3. Check Payment Status
```
GET /api/mpesa/payment/{receiptNumber}

Response:
{
  "receiptNumber": "LHG31H500J6",
  "phoneNumber": "254712345678",
  "amount": 1000.00,
  "status": "CONFIRMED",
  "tillNumber": "123456",
  "customerName": "254712345678",
  "createdAt": "2024-01-20T12:30:00"
}
```

### 4. API Status Check
```
GET /api/mpesa/status

Response:
{
  "service": "M-Pesa C2B Backend",
  "status": "RUNNING",
  "version": "1.0.0"
}
```

### 5. Health Check
```
GET /health
or
GET /actuator/health

Response: "OK"
```

## WebSocket Integration with uniCenta POS

### Connection
```javascript
const ws = new WebSocket('ws://your-backend:8085/ws/payments');

ws.onopen = () => {
  console.log('Connected to payment backend');
};

ws.onmessage = (event) => {
  const notification = JSON.parse(event.data);
  
  if (notification.eventType === 'PAYMENT_CONFIRMED') {
    console.log('Payment confirmed for till:', notification.tillNumber);
    console.log('Receipt:', notification.receiptNumber);
    console.log('Amount:', notification.amount);
    
    // Show popup in uniCenta POS
    showPaymentPopup(notification);
  }
};
```

### WebSocket Message Format
```json
{
  "eventType": "PAYMENT_CONFIRMED",
  "receiptNumber": "LHG31H500J6",
  "phoneNumber": "254712345678",
  "amount": 1000.00,
  "status": "CONFIRMED",
  "tillNumber": "123456",
  "timestamp": "2024-01-20T12:30:00"
}
```

## Building & Running

### Build
```bash
mvn clean package
```

### Run
```bash
java -jar target/mpesa-cloud-backend-1.0.0.jar
```

### Development (with IDE)
```bash
mvn spring-boot:run
```

### Docker Deployment
```dockerfile
FROM openjdk:17-jdk-slim
COPY target/mpesa-cloud-backend-1.0.0.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
EXPOSE 8085
```

## Flow Diagram

```
1. uniCenta POS sends payment request
   ↓
2. POST /api/mpesa/c2b/initiate
   {phoneNumber, amount, tillNumber}
   ↓
3. MpesaService generates STK Push
   ↓
4. Customer enters M-Pesa PIN
   ↓
5. Safaricom validates & sends callback
   ↓
6. POST /api/mpesa/c2b/confirmation (Safaricom → Backend)
   ↓
7. PaymentService saves to MySQL
   ↓
8. WebSocket broadcasts to connected POS
   ↓
9. uniCenta POS receives PAYMENT_CONFIRMED
   ↓
10. Show popup & update sale status to COMPLETED
```

## Database Schema

```sql
CREATE TABLE payment (
  receipt_number VARCHAR(255) PRIMARY KEY,
  phone_number VARCHAR(255),
  amount DECIMAL(15, 2),
  customer_name VARCHAR(255),
  status VARCHAR(255),
  till_number VARCHAR(255),
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- Useful indices for queries
CREATE INDEX idx_till_number ON payment(till_number);
CREATE INDEX idx_phone_number ON payment(phone_number);
CREATE INDEX idx_status ON payment(status);
CREATE INDEX idx_created_at ON payment(created_at);
```

## Security Considerations

1. **HTTPS in Production**: Always use HTTPS for Safaricom callbacks
2. **Consumer Credentials**: Store in environment variables, never commit to git
3. **Callback Validation**: Implement signature verification with Safaricom
4. **Rate Limiting**: Implement per IP/phone number rate limits
5. **Payment Idempotency**: Check duplicate receipts before processing
6. **Logging**: Monitor for suspicious patterns

## Monitoring & Logs

The application logs all operations:
- Payment initiation requests
- Callback reception and processing
- WebSocket connection events
- Database operations
- Error conditions

Check logs for:
```bash
tail -f nohup.out | grep "ERROR\|WARNING"
```

## Environment Variables (Optional)

For production deployment:
```bash
export MPESA_CONSUMER_KEY=your_key
export MPESA_CONSUMER_SECRET=your_secret
export MPESA_SHORT_CODE=your_code
export MPESA_PASSKEY=your_passkey
export MPESA_CALLBACK_URL=https://your-domain.com/api/mpesa/c2b/confirmation
export DB_URL=jdbc:mysql://prod-db:3306/mpesa_cloud
export DB_USER=mpesa_prod
export DB_PASSWORD=strong_password
```

## Troubleshooting

### Payment not saved to database
- Check MySQL connection in application.properties
- Verify database and table exist
- Check Spring Data JPA logs for errors

### WebSocket notifications not reaching POS
- Verify POS WebSocket client is connected to `/ws/payments`
- Check WebSocket connection logs
- Ensure firewall allows WebSocket connections (port 8085)

### Safaricom callback not received
- Verify callback URL is publicly accessible
- Check /api/mpesa/c2b/confirmation endpoint logs
- Ensure security config allows unauthenticated access

### M-Pesa STK Push not triggering
- Verify consumer credentials are correct
- Check Safaricom sandbox/production API status
- Ensure phone number format is valid (254XXXXXXXXX)

## Support & Contact

For issues:
1. Check logs first
2. Verify all credentials are correct
3. Test endpoints with Postman
4. Check Safaricom API documentation
5. Enable detailed logging if needed

## License

This project is part of the uniCenta POS + M-Pesa integration suite.
