# M-Pesa Backend Testing Guide

## Overview

This guide covers testing the M-Pesa C2B Backend integration with uniCenta POS.

## Testing Tools

### 1. Postman
- Import: `M-Pesa-Backend-API.postman_collection.json`
- Test all endpoints with pre-configured requests
- Validate request/response structures

### 2. cURL
- Command-line testing
- Easy automation with shell scripts

### 3. MySQL Workbench
- Visual database management
- Query verification

## Test Scenarios

### Scenario 1: Complete Payment Flow

**Step 1: Initiate C2B Payment**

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

**Expected Response:**
```json
{
  "status": "SUCCESS",
  "message": "STK Push initiated. Customer will receive a prompt to enter M-Pesa PIN.",
  "receiptNumber": null,
  "transactionId": "uuid-here"
}
```

**Step 2: Simulate Safaricom Callback**

```bash
curl -X POST http://localhost:8085/api/mpesa/c2b/confirmation \
  -H "Content-Type: application/json" \
  -d '{
    "Body": {
      "stkCallback": {
        "MerchantRequestID": "29115-34620561-1",
        "CheckoutRequestID": "ws_CO_DMZ_123456789",
        "ResultCode": 0,
        "ResultDesc": "The service request has been accepted successfully.",
        "CallbackMetadata": {
          "Item": [
            {"Name": "Amount", "Value": 1000},
            {"Name": "MpesaReceiptNumber", "Value": "LHG31H500J6"},
            {"Name": "PhoneNumber", "Value": 254712345678},
            {"Name": "TransactionDate", "Value": 20240120123000}
          ]
        }
      }
    }
  }'
```

**Expected Response:**
```json
{
  "ResultCode": "0",
  "ResultDesc": "Confirmed"
}
```

**Step 3: Verify Payment Saved**

```bash
curl -X GET http://localhost:8085/api/mpesa/payment/LHG31H500J6
```

**Expected Response:**
```json
{
  "receiptNumber": "LHG31H500J6",
  "phoneNumber": "254712345678",
  "amount": 1000.00,
  "status": "CONFIRMED",
  "tillNumber": "DEFAULT_TILL",
  "customerName": "254712345678",
  "createdAt": "2024-01-20T12:30:00"
}
```

**Step 4: Verify WebSocket Notification**

Connect to WebSocket endpoint and verify JSON notification:

```javascript
const ws = new WebSocket('ws://localhost:8085/ws/payments');

ws.onmessage = (event) => {
  console.log('Received:', event.data);
  // Should log:
  // {
  //   "eventType": "PAYMENT_CONFIRMED",
  //   "receiptNumber": "LHG31H500J6",
  //   "phoneNumber": "254712345678",
  //   "amount": 1000,
  //   "status": "CONFIRMED",
  //   "tillNumber": "DEFAULT_TILL",
  //   "timestamp": "2024-01-20T12:30:00"
  // }
};
```

### Scenario 2: Validation Testing

**Test Invalid Phone Number**
```bash
curl -X POST http://localhost:8085/api/mpesa/c2b/initiate \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber": "", "amount": 1000, "tillNumber": "123456", "shortCode": "174379"}'
```
**Expected:** 400 Bad Request with validation error

**Test Invalid Amount**
```bash
curl -X POST http://localhost:8085/api/mpesa/c2b/initiate \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber": "+254712345678", "amount": 0, "tillNumber": "123456", "shortCode": "174379"}'
```
**Expected:** 400 Bad Request - "Amount must be greater than 0"

**Test Missing Till Number**
```bash
curl -X POST http://localhost:8085/api/mpesa/c2b/initiate \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber": "+254712345678", "amount": 1000, "shortCode": "174379"}'
```
**Expected:** 400 Bad Request with validation error

### Scenario 3: Failed Payment

```bash
curl -X POST http://localhost:8085/api/mpesa/c2b/confirmation \
  -H "Content-Type: application/json" \
  -d '{
    "Body": {
      "stkCallback": {
        "MerchantRequestID": "29115-34620561-2",
        "CheckoutRequestID": "ws_CO_DMZ_FAILED",
        "ResultCode": 1,
        "ResultDesc": "User cancelled the transaction",
        "CallbackMetadata": {}
      }
    }
  }'
```

**Expected Response:**
```json
{
  "ResultCode": "0",
  "ResultDesc": "Payment failed"
}
```

### Scenario 4: Database Verification

```sql
-- Check payment table
SELECT * FROM payment WHERE receipt_number = 'LHG31H500J6';

-- Count total payments
SELECT COUNT(*) as total_payments, status FROM payment GROUP BY status;

-- Get payments for specific till
SELECT * FROM payment WHERE till_number = '123456' ORDER BY created_at DESC;

-- Payment summary
SELECT * FROM vw_till_payment_summary WHERE till_number = '123456';
```

### Scenario 5: WebSocket Multiple Connections

```javascript
// Connection 1 (Till 001)
const ws1 = new WebSocket('ws://localhost:8085/ws/payments');
ws1.onmessage = (e) => console.log('Till 001 received:', e.data);

// Connection 2 (Till 002)
const ws2 = new WebSocket('ws://localhost:8085/ws/payments');
ws2.onmessage = (e) => console.log('Till 002 received:', e.data);

// Both should receive the same notification when payment is confirmed
```

## Load Testing

### Using Apache JMeter

1. Create test plan with 100 concurrent users
2. Ramp-up 10 seconds
3. Loop count 10 per user
4. Monitor:
   - Average response time
   - 95th percentile response time
   - Error rate
   - Throughput

### Using curl Loop

```bash
#!/bin/bash
for i in {1..100}; do
  curl -X POST http://localhost:8085/api/mpesa/c2b/initiate \
    -H "Content-Type: application/json" \
    -d "{\"phoneNumber\": \"+25471234567${i}\", \"amount\": 1000, \"tillNumber\": \"${i}\", \"shortCode\": \"174379\"}" \
    &
done
wait
```

## Performance Baselines

**Expected Performance (Single Instance):**
- Initiate payment: < 100ms
- Confirmation callback: < 200ms
- Database save: < 50ms
- WebSocket broadcast: < 50ms
- Throughput: > 1000 req/sec

## Debug Logging

### Enable Debug Logging

Update `application.properties`:
```properties
logging.level.root=INFO
logging.level.com.cloud.mpesa=DEBUG
logging.level.org.springframework.security=DEBUG
logging.level.org.hibernate.SQL=DEBUG
```

### View Logs

```bash
# Real-time log monitoring
tail -f nohup.out

# Search for specific events
grep "initiateC2BPayment" nohup.out
grep "processPaymentConfirmation" nohup.out
grep "WebSocket" nohup.out

# Count errors
grep ERROR nohup.out | wc -l
```

## Health Check Scripts

### Bash Script
```bash
#!/bin/bash
# check-health.sh

echo "Checking M-Pesa Backend Health..."

# Check API
api_status=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8085/api/mpesa/status)
echo "API Status Endpoint: $api_status"

# Check Health
health=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8085/health)
echo "Health Endpoint: $health"

# Check Database
db_check=$(curl -s http://localhost:8085/api/mpesa/status | grep -c "RUNNING")
if [ $db_check -eq 1 ]; then
  echo "Database: Connected"
else
  echo "Database: Not responding"
fi

# Check WebSocket
echo "WebSocket: ws://localhost:8085/ws/payments"
```

## Common Issues & Solutions

### Issue: Port Already in Use
```bash
# Find process
lsof -i :8085

# Kill it
kill -9 <PID>
```

### Issue: MySQL Connection Failed
```bash
# Verify MySQL is running
sudo systemctl status mysql

# Test connection
mysql -h localhost -u mpesa_user -p -e "SELECT 1;"
```

### Issue: Payment Not Saved
```bash
# Check application logs
grep "ERROR" nohup.out

# Verify database exists
mysql -u root -p -e "SHOW DATABASES;"

# Check payment table
mysql -u mpesa_user -p mpesa_cloud -e "DESC payment;"
```

### Issue: WebSocket Not Connecting
- Verify backend is running
- Check firewall allows port 8085
- Verify client uses correct URL: `ws://` not `http://`
- Check browser console for WebSocket errors

## Test Automation Script

```bash
#!/bin/bash
# test-automation.sh

set -e

API_URL="http://localhost:8085"
PHONE="+254712345678"
AMOUNT=1000
TILL="123456"
SHORT_CODE="174379"

echo "Starting M-Pesa Backend Tests..."
echo ""

# Test 1: Health Check
echo "Test 1: Health Check"
curl -s "$API_URL/health"
echo -e "\n"

# Test 2: API Status
echo "Test 2: API Status"
curl -s "$API_URL/api/mpesa/status" | jq '.'
echo ""

# Test 3: Initiate Payment
echo "Test 3: Initiate C2B Payment"
RESPONSE=$(curl -s -X POST "$API_URL/api/mpesa/c2b/initiate" \
  -H "Content-Type: application/json" \
  -d "{\"phoneNumber\": \"$PHONE\", \"amount\": $AMOUNT, \"tillNumber\": \"$TILL\", \"shortCode\": \"$SHORT_CODE\"}")
echo "$RESPONSE" | jq '.'
echo ""

# Test 4: Confirm Payment
echo "Test 4: Simulate C2B Confirmation"
CONFIRM=$(curl -s -X POST "$API_URL/api/mpesa/c2b/confirmation" \
  -H "Content-Type: application/json" \
  -d '{
    "Body": {
      "stkCallback": {
        "MerchantRequestID": "TEST-1",
        "CheckoutRequestID": "TEST-CHK-1",
        "ResultCode": 0,
        "ResultDesc": "Success",
        "CallbackMetadata": {
          "Item": [
            {"Name": "Amount", "Value": 1000},
            {"Name": "MpesaReceiptNumber", "Value": "TEST12345"},
            {"Name": "PhoneNumber", "Value": 254712345678},
            {"Name": "TransactionDate", "Value": 20240120123000}
          ]
        }
      }
    }
  }')
echo "$CONFIRM" | jq '.'
echo ""

echo "All tests completed!"
```

## Monitoring Checklist

- [ ] Backend process is running
- [ ] Port 8085 is listening
- [ ] Database connection is active
- [ ] No error logs in past 5 minutes
- [ ] WebSocket connections > 0
- [ ] Response times < 200ms
- [ ] CPU usage < 30%
- [ ] Memory usage < 50%
- [ ] Disk space > 5GB
- [ ] Network latency < 50ms
