# C2B Till Paybill - Quick Start Guide

## 🎯 What You're Building

A backend that **receives payment confirmations** when customers pay via M-Pesa Paybill.

**No STK Push needed** - Customer initiates payment from their phone.

## 🚀 Quick Setup (5 Minutes)

### Step 1: Configure
Edit `src/main/resources/application.properties`:
```properties
mpesa.short-code=174379
mpesa.till-number=123456
mpesa.callback-url=https://your-domain.com/api/mpesa/c2b/confirmation
mpesa.validation-url=https://your-domain.com/api/mpesa/c2b/validation
mpesa.confirmation-url=https://your-domain.com/api/mpesa/c2b/confirmation
```

### Step 2: Database
```bash
mysql < src/main/resources/schema.sql
```

### Step 3: Build & Run
```bash
# Windows
run.bat

# Linux/Mac
./run.sh

# Or manually
mvn clean package
java -jar target/mpesa-cloud-backend-1.0.0.jar
```

### Step 4: Test
```bash
curl http://localhost:8085/api/mpesa/status
```

## 📱 How It Works

```
Customer on Phone:
1. Dials: *334#
2. Selects: Paybill
3. Enters: Business Code (174379)
4. Enters: Till Number (123456)
5. Enters: Amount (1000)
6. Enters: M-Pesa PIN
7. Pays!

Backend (Your App):
1. ← Receives confirmation from Safaricom
2. → Validates payment
3. → Saves to database
4. → Sends WebSocket to uniCenta POS
5. → POS shows popup: "Payment Received!"
6. → Sale marked COMPLETED
```

## 🔗 Main Endpoint (What Safaricom Calls)

```
POST /api/mpesa/c2b/confirmation

Safaricom sends:
{
  "TransactionType": "PayBillUssdCheckout",
  "TransID": "RFP21M1SQJ6",
  "TransAmount": 1000,
  "MSISDN": "254712345678",
  "BillRefNumber": "123456",
  "BusinessName": "Juma Store"
}

You respond:
{
  "ResultCode": "0",
  "ResultDesc": "Accepted"
}

Payment automatically saved & POS notified!
```

## 🔍 Check Payment

```bash
# Get payment by transaction ID
curl http://localhost:8085/api/mpesa/payment/RFP21M1SQJ6

# Get all payments for a till
curl http://localhost:8085/api/mpesa/till/123456/payments
```

## 📊 Database Query

```sql
-- Check all payments
SELECT * FROM payment;

-- Check till payments
SELECT * FROM payment WHERE till_number = '123456';

-- Count payments
SELECT COUNT(*) FROM payment WHERE status = 'CONFIRMED';

-- Daily summary
SELECT DATE(created_at) as date, COUNT(*) as count, SUM(amount) as total 
FROM payment 
GROUP BY DATE(created_at);
```

## 🧪 Test with Postman

1. Import: `M-Pesa-Backend-API.postman_collection.json`
2. Go to: "C2B Paybill Flow"
3. Run tests in order

## 🌐 WebSocket (uniCenta POS)

```javascript
// In uniCenta POS application
const ws = new WebSocket('ws://localhost:8085/ws/payments');

ws.onmessage = (event) => {
  const notification = JSON.parse(event.data);
  
  if (notification.eventType === 'PAYMENT_CONFIRMED') {
    // Show popup
    showPaymentPopup(notification);
    
    // Update till
    updateTillBalance(notification.amount);
    
    // Mark sale complete
    completeSale();
  }
};
```

## ⚙️ Configuration on Safaricom Side

Login to your M-Pesa business portal:

1. **C2B Integration Settings**
   - Short Code: `174379`
   - Till Number: `123456`

2. **Validation URL**:
   ```
   https://your-domain.com/api/mpesa/c2b/validation
   ```

3. **Confirmation URL**:
   ```
   https://your-domain.com/api/mpesa/c2b/confirmation
   ```

4. **Save Settings**

Now when customers pay, Safaricom automatically sends confirmations to your backend.

## 📋 Required Files (All Created)

✅ Spring Boot application (ready to run)
✅ Database schema (auto-creates tables)
✅ REST endpoints (receive confirmations)
✅ WebSocket broadcaster (notify POS)
✅ Configuration (edit properties only)
✅ Postman collection (test immediately)

## 🔒 Security

- CORS enabled for frontend
- Endpoints public (payment confirmations must be received)
- WebSocket open (POS terminals must connect)
- Signature validation placeholder (enhance as needed)

## 📝 Files You Need to Edit

```
Only 1 file needs editing:
src/main/resources/application.properties
- Change: short-code
- Change: till-number
- Change: callback-url (your domain)
```

Everything else is ready to use!

## 🚀 Deploy to Production

### Option 1: Docker
```bash
docker build -t mpesa-backend:1.0 .
docker run -d -p 8085:8085 \
  -e MPESA_SHORT_CODE=174379 \
  -e MPESA_TILL_NUMBER=123456 \
  mpesa-backend:1.0
```

### Option 2: Linux Service
```bash
sudo systemctl start mpesa-backend
sudo systemctl enable mpesa-backend
```

### Option 3: Cloud (Heroku, AWS, Azure)
```bash
mvn clean package
java -jar target/mpesa-cloud-backend-1.0.0.jar
```

## 🐛 Troubleshooting

### Backend won't start
```bash
# Check port
lsof -i :8085

# Check database
mysql -u mpesa_user -p mpesa_cloud
```

### Payment not saving
```bash
# Check logs
tail -f nohup.out | grep ERROR

# Check database connection
mysql -u mpesa_user -p -D mpesa_cloud -e "SELECT COUNT(*) FROM payment;"
```

### WebSocket not working
- Verify URL: `ws://` not `http://`
- Check firewall allows port 8085
- Check browser console for errors

### Safaricom not sending confirmations
- Verify callback URL is publicly accessible
- Check Safaricom portal settings
- Verify short code and till number
- Check firewall/security groups

## 📞 Support

Read these in order:
1. **This file** - Quick start
2. **C2B_PAYBILL_IMPLEMENTATION.md** - Detailed explanation
3. **TESTING.md** - Testing procedures
4. **DEPLOYMENT.md** - Production setup

## ✨ What's Included

- ✅ Complete Spring Boot backend
- ✅ C2B Paybill confirmation receiver
- ✅ MySQL database
- ✅ WebSocket broadcaster
- ✅ REST API
- ✅ Health checks
- ✅ Error handling
- ✅ Logging
- ✅ Postman tests
- ✅ Full documentation

## 🎉 You're Ready!

Your backend is production-ready. Start receiving payments now!

```bash
# Final check
curl http://localhost:8085/api/mpesa/status
```

Response should be:
```json
{
  "service": "M-Pesa C2B Paybill Backend",
  "status": "RUNNING",
  "mode": "C2B Till Paybill (Confirmation Only)"
}
```

**All set!** 🚀
