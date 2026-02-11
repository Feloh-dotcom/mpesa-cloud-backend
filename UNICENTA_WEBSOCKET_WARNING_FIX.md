# ⚠️ UniCenta WebSocket Connection Warning - Fix Guide

## The Warning
```
Warning: Could not connect to payment backend WebSocket.
In offline mode, payments will be queued.
If online, check your connection settings.
```

## What This Means
UniCenta is configured to connect to a payment backend WebSocket endpoint, but it cannot reach it. This is a **configuration issue in UniCenta**, not your Spring Boot backend.

---

## How to Fix This in UniCenta

### Step 1: Open UniCenta Administration
1. Launch **UniCenta POS**
2. Go to **File** → **Administration** (or **Tools** → **Administration**)
3. Enter your admin password

### Step 2: Navigate to Backend Settings
1. Look for **System** → **Configuration**
2. Find **Payment Backend** or **Connectivity** section
3. Look for **WebSocket URL** or **Backend URL** field

### Step 3: Check Current Configuration
The field should currently show something like:
- `wss://smarteq.shop/ws/payments` (for HTTPS)
- `ws://localhost:8085/ws/payments` (for local testing)
- Or another WebSocket endpoint

### Step 4: Verify the URL is Correct
Your backend has these WebSocket endpoints available:
```
wss://smarteq.shop/ws/dashboard    ← For sales dashboard
wss://smarteq.shop/ws/payments     ← For payment notifications
```

**For Production (HTTPS):**
```
wss://smarteq.shop/ws/payments
```

**For Local Testing:**
```
ws://localhost:8085/ws/payments
```

### Step 5: Check Connection Settings
1. Verify the URL is exactly correct (no extra spaces)
2. Check that HTTPS/WSS is used (not HTTP/WS) for production
3. Verify your internet connection is active
4. Check firewall isn't blocking WebSocket connections

### Step 6: Save and Restart
1. Click **Save** or **Apply**
2. Close UniCenta completely
3. Reopen UniCenta
4. The warning should disappear if connection succeeds

---

## Troubleshooting

### If Warning Still Appears

**Check 1: Backend Server is Running**
```bash
# SSH to your server and check
curl https://smarteq.shop/api/health
# Should return 200 OK or similar success response
```

**Check 2: WebSocket is Enabled**
The backend should have WebSocket config. Check if the file exists:
```bash
src/main/java/com/cloud/mpesa/websocket/WebSocketConfig.java
```

**Check 3: Firewall Rules**
WebSocket requires:
- Port 443 (HTTPS/WSS) - should be open
- Or port 8085 (HTTP/WS) if using local connection

**Check 4: Check UniCenta Logs**
1. Find UniCenta log location (from Step 8 in UNICENTA_CONFIGURATION_GUIDE)
2. Look for recent errors
3. Search for "WebSocket" errors

**Check 5: Test WebSocket Connection**
From your server:
```bash
# Test if WebSocket endpoint is responding
wscat -c wss://smarteq.shop/ws/payments

# Or test with curl (will fail gracefully but shows it responds)
curl -i -N -H "Connection: Upgrade" \
  -H "Upgrade: websocket" \
  -H "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==" \
  -H "Sec-WebSocket-Version: 13" \
  https://smarteq.shop/ws/payments
```

---

## Important Notes

1. **This is a NonCritical Warning**: 
   - Sales submissions work fine (you verified they work)
   - The warning is about payment notifications only
   - Payments will be queued offline and sync when online

2. **Two Separate Systems**:
   - Sales endpoint: `/api/sales/submit` ✅ Working
   - Payment WebSocket: `/ws/payments` ⚠️ Optional feature

3. **You Can Safely Ignore It For Now** if:
   - Sales are being submitted successfully
   - Sales appear on dashboard
   - You don't need real-time payment notifications in UniCenta

---

## Backend WebSocket Endpoints (for Reference)

Your backend has these WebSocket endpoints configured:

| Endpoint | Purpose | Location |
|----------|---------|----------|
| `/ws/dashboard` | Dashboard real-time sales updates | SalesWebSocketHandler |
| `/ws/payments` | Payment notifications | PaymentWebSocketHandler |

Both are configured in:
```
src/main/java/com/cloud/mpesa/websocket/WebSocketConfig.java
```

---

## Next Steps

**Option A: Fix It Properly**
1. Update UniCenta WebSocket URL
2. Restart UniCenta
3. Verify connection succeeds

**Option B: Ignore It (if not using payment notifications)**
1. The warning is informational
2. Sales work fine without it
3. Queued payments will sync when connection is available

**Option C: Disable It in UniCenta**
1. Open UniCenta Administration
2. Find **Payment Backend** settings
3. Set to **Offline Mode** or **Disabled**
4. This prevents the warning

---

## Summary

- ✅ Your sales endpoint is working perfectly
- ⚠️ The WebSocket warning is about optional payment notifications
- 🔧 Either fix the UniCenta WebSocket configuration or safely ignore it
- 📊 Dashboard and sales persistence are unaffected

The warning appears because UniCenta is trying to connect to a WebSocket that may not be configured in it yet. This is separate from your sales submission endpoint which is working correctly.
