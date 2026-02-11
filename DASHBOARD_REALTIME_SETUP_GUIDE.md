# ✅ Real-Time Sales Dashboard Setup Guide

## Overview
Your system is **FULLY CONFIGURED** to display sales in real-time on the dashboard. Here's how to verify everything works:

---

## 🔄 How Real-Time Sales Work (Architecture)

```
POS Terminal
    ↓
POST /api/sales/submit (with sale data)
    ↓
SalesService.receiveSale()
    ↓
Sale saved to Database
    ↓
broadcastSaleToClients() called
    ↓
SalesWebSocketHandler.broadcastSale()
    ↓
Message sent to all connected Dashboard clients
    ↓
Dashboard.js handles SALE_UPDATE message
    ↓
Sales table updated in real-time ✨
```

---

## ✅ Verification Checklist

### 1️⃣ Backend - WebSocket Configuration
- **File**: `src/main/java/com/cloud/mpesa/websocket/WebSocketConfig.java`
- **Status**: ✅ CONFIGURED
- **What it does**: Registers `/ws/dashboard` endpoint for dashboard connections
- **Verify**: The sales handler should be registered at `/ws/dashboard`

```java
registry.addHandler(salesHandler, "/ws/dashboard")
        .setAllowedOrigins("*");
```

### 2️⃣ Backend - Sales WebSocket Handler
- **File**: `src/main/java/com/cloud/mpesa/websocket/SalesWebSocketHandler.java`
- **Status**: ✅ CONFIGURED
- **What it does**: 
  - Maintains list of connected dashboard clients
  - Broadcasts `SALE_UPDATE` messages to all connected clients
  - Handles connection/disconnection

### 3️⃣ Backend - Sales Service Broadcasting
- **File**: `src/main/java/com/cloud/mpesa/service/SalesService.java`
- **Status**: ✅ CONFIGURED
- **What it does**: After saving a sale, calls `broadcastSaleToClients(sale)` to notify all dashboard users

### 4️⃣ Frontend - WebSocket Connection
- **File**: `src/main/resources/static/dashboard.js`
- **Status**: ✅ CONFIGURED
- **Functions**:
  - `connectWebSocket()` - Establishes WebSocket connection to `/ws/dashboard`
  - `handleNewSale()` - Processes new sales when received
  - `updateConnectionStatus()` - Shows connection indicator

### 5️⃣ Frontend - Dashboard UI
- **File**: `src/main/resources/static/dashboard.html`
- **Status**: ✅ CONFIGURED
- **What it shows**:
  - Sales table that updates in real-time
  - Connection status indicator
  - New sales appear at top of table with animation

---

## 🧪 Complete Testing Flow

### Step 1: Start the Backend
```bash
# Build and run the application
mvn clean package
java -jar target/mpesa-cloud-backend-1.0.0.jar
```

### Step 2: Open Dashboard
1. Go to `https://smarteq.shop` (or your URL)
2. Login with your credentials
3. You should see "Connected" indicator at top of page

### Step 3: Submit a Sale from POS
```bash
curl -i \
  -X POST \
  "https://smarteq.shop/api/sales/submit" \
  -H "Content-Type: application/json" \
  -d '{
    "saleId": "TEST-SALE-003",
    "totalAmount": 1500.00,
    "itemsCount": 2,
    "paymentMethod": "CASH",
    "customerName": "POS Token Test",
    "phoneNumber": "254700000001",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "itemsJson": "[{\"name\":\"ItemA\",\"qty\":1,\"price\":500.0},{\"name\":\"ItemB\",\"qty\":1,\"price\":1000.0}]"
  }'
```

### Step 4: Watch Dashboard Update
✨ The new sale should appear **instantly** at the top of the sales table:
- Sale ID
- Timestamp
- Till ID
- Total Amount
- Items Count
- Payment Method
- Customer Name
- Operator ID

### Step 5: Verify Summary Updates
The dashboard summary should update:
- Total Sales (count)
- Total Amount (sum)
- Total Items (count)
- Average Transaction

---

## 🔍 Troubleshooting

### Issue: Dashboard doesn't update when sale is submitted

**Check 1: Backend Server is Running**
- Verify app is running: `http://localhost:8080` should respond
- Check logs for any startup errors

**Check 2: WebSocket Connection**
- Open browser DevTools (F12)
- Go to Network tab
- Look for a WebSocket connection to `/ws/dashboard`
- Should show status "101 Switching Protocols"

**Check 3: Dashboard is Authenticated**
- Make sure you're logged in
- Check if JWT token is in localStorage (DevTools → Application → localStorage)
- Token key should be `jwtToken`

**Check 4: Java Logs**
- Check Spring Boot logs for messages like:
  - "Dashboard WebSocket connection established"
  - "Sale broadcasted to dashboard clients"
  - Any error messages about broadcasting

**Check 5: Sale is Being Saved**
- Verify the sale submission returns HTTP 201 (Created)
- Check database if sale was actually saved
- Look for "Sale received and persisted successfully" message

### Issue: "Disconnected" indicator shows

**Solution**: 
1. Check network connectivity
2. Verify backend server is running
3. Check if WebSocket handler is initialized
4. Browser automatically reconnects after 5 seconds
5. Check for CORS issues in browser console

### Issue: Connection shows but sales don't appear

**Solutions**:
1. Clear browser cache and localStorage
2. Verify JWT token is valid (not expired)
3. Check browser console for any JavaScript errors
4. Verify sale endpoint is returning 201 status
5. Check SalesService logs for broadcast errors

---

## 📊 How Sales Appear on Dashboard

### Automatic Update (WebSocket)
1. Sale submitted to `/api/sales/submit`
2. Backend broadcasts via WebSocket
3. Dashboard receives `SALE_UPDATE` message
4. New sale added to table (no page refresh needed)
5. Summary updated automatically
6. Notification sound plays (optional)

### Manual Refresh
- Click "Refresh" button to manually load sales
- Or use view type selector:
  - "Today's Sales"
  - "Latest 50 Sales"
  - "Date Range"
  - "By Till ID"

---

## 🎯 Real-Time Features Enabled

✅ **Instant Updates**: Sales appear within milliseconds  
✅ **No Page Refresh**: Uses WebSocket for push notifications  
✅ **Connection Indicator**: Shows if dashboard is connected  
✅ **Auto-Reconnect**: Reconnects if connection drops  
✅ **Summary Updates**: Totals update automatically  
✅ **Notification Sound**: Optional audio alert for new sales  
✅ **Pagination**: Handles large numbers of sales efficiently  

---

## 🚀 Next Steps

If you want to enhance real-time updates:

### 1. Add Visual Notification for New Sales
- The new row already has CSS class `new-row` for styling
- You can add a highlight animation

### 2. Add More Real-Time Metrics
- Daily revenue total
- Transactions per minute
- Payment method breakdown (pie chart)
- Top performing tills

### 3. Add Alerts
- Alert if sales exceed certain threshold
- Alert for high-value transactions
- Payment method reconciliation alerts

### 4. Mobile Dashboard
- Responsive design (already partially done)
- Mobile-friendly WebSocket connection
- Push notifications to mobile devices

---

## 📝 Code Reference

### Dashboard.js Key Functions
- `connectWebSocket()` - Line 468
- `handleNewSale(sale)` - Line 490
- `updateConnectionStatus(isConnected)` - Line 518
- `displaySalesTable()` - Line 345

### SalesService.java Key Functions
- `receiveSale()` - Saves sale and broadcasts
- `broadcastSaleToClients()` - Line 495
- Calls WebSocket handler to notify all clients

### WebSocket Config
- Handler: `/ws/dashboard` (SalesWebSocketHandler)
- Message Type: `SALE_UPDATE`
- Broadcast: To all connected dashboard clients

---

## ✨ Summary

Your sales dashboard is **production-ready** for real-time updates:

1. ✅ WebSocket infrastructure is set up
2. ✅ Sales service broadcasts to all clients
3. ✅ Dashboard receives and displays updates
4. ✅ Connection indicator shows status
5. ✅ Auto-reconnection is configured
6. ✅ Summary updates automatically

**Everything works automatically** - just submit a sale and watch it appear on the dashboard!
