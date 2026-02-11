# 📱 UniCenta POS Configuration Guide

## Objective
Configure UniCenta POS to send all completed sales to your backend API endpoint:
```
https://smarteq.shop/api/sales/submit
```

---

## 🔧 Step-by-Step Configuration

### STEP 1: Open UniCenta Application
1. Launch **UniCenta POS** on your POS terminal
2. You should see the main POS dashboard
3. Look for **Settings** or **Configuration** menu (usually in top menu or admin area)

---

### STEP 2: Access Administration Panel
1. Click **File** menu (or **Menu** depending on version)
2. Select **Administration** or **Settings**
3. You may be prompted for admin password (default is often blank or "admin")
4. Enter the password and confirm

**If you don't see Administration:**
- Try right-clicking on the main window
- Look for **Tools** → **Administration**
- Or press **Ctrl + Alt + A** (keyboard shortcut)

---

### STEP 3: Navigate to Integration/API Settings
Once in Administration Panel:

1. Look for one of these sections:
   - **System** → **Integration**
   - **Configuration** → **API Settings**
   - **Modules** → **Integration**
   - **Tools** → **Extensions**

2. Find **API Integration** or **Remote API** or **Sales Integration**

**Alternative Path (if above doesn't work):**
- Look for **Plugins** folder
- Find **Remote Sales API** or **Cloud Integration** plugin
- Click **Configure**

---

### STEP 4: Configure API Endpoint
You should see a form with these fields:

#### 4a. Enable API Integration
- ☑️ **Enable Remote API** / **Enable Cloud Integration** (CHECK THIS BOX)

#### 4b. Set Endpoint URL
Look for field labeled:
- "API URL" or "Remote API URL" or "Endpoint" or "Server URL"

**Enter this URL:**
```
https://smarteq.shop/api/sales/submit
```

#### 4c. Set Request Method
- Select: **POST** (should be default)

#### 4d. Authentication (if required)
If you see authentication fields:
- **Username**: (leave blank for now - your API accepts public submissions)
- **Password**: (leave blank)
- **Auth Type**: Choose "None" or "No Authentication"

*Note: Your `/api/sales/submit` endpoint doesn't require authentication*

---

### STEP 5: Configure Sale Data Format
Look for section: **Data Format** or **Request Format**

Make sure it's set to:
- ☑️ **JSON** (not XML)

---

### STEP 6: Required Fields Mapping
UniCenta should send these fields in JSON format (this is likely auto-mapped):

```json
{
  "saleId": "UNIQUE_SALE_ID",
  "totalAmount": 1500.00,
  "itemsCount": 2,
  "paymentMethod": "CASH",
  "customerName": "Customer Name",
  "phoneNumber": "254700000001",
  "tillId": "TILL-001",
  "terminalId": "TERM-001",
  "operatorId": "OP-001",
  "itemsJson": "[{\"name\":\"Item1\",\"qty\":1,\"price\":500.0}]"
}
```

**Important Fields:**
- `saleId` - MUST be unique per sale (use timestamp + terminal ID)
- `totalAmount` - Total transaction amount
- `itemsCount` - Number of items sold
- `paymentMethod` - CASH, CARD, MPESA, CHEQUE, etc.
- `tillId` - Your till/register ID
- `terminalId` - Your POS terminal ID
- `operatorId` - Cashier/operator ID

---

### STEP 7: Configure When to Send
Look for: **Trigger** or **When to Send** or **Send on Event**

Select:
- ☑️ **On Sale Completion** / **After Sale Finalized**
- ☑️ **On Payment Received**

Make sure it's configured to send **AFTER** the sale is complete, not before.

---

### STEP 8: Enable Logging (Important for Debugging)
Look for: **Enable Logging** or **Debug Mode**

- ☑️ **Enable API Logging** (YES - helps troubleshoot)
- Set log level: **Info** or **Debug**
- Log location: Note where logs are stored (usually in UniCenta folder)

---

### STEP 9: Test Connection
Look for: **Test Connection** or **Send Test Sale** button

1. Click **Test Connection**
2. You should see one of these results:
   - ✅ "Connection Successful"
   - ✅ "HTTP 201 - Sale Created"
   - ❌ Any error message

**If Test Fails:**
- Check URL is correct: `https://smarteq.shop/api/sales/submit`
- Check internet connectivity on POS terminal
- Check if backend server is running
- Check firewall isn't blocking HTTPS

---

### STEP 10: Save Configuration
1. Click **Save** or **Apply** button
2. You should see: "Configuration Saved Successfully"
3. Restart UniCenta application to ensure settings are loaded

---

## ✅ Verification Steps

After configuration, verify it's working:

### Verification 1: Complete a Test Sale
1. Go back to main POS screen
2. Create a test sale:
   - Add an item (or use existing items)
   - Enter quantity: 1
   - Enter amount: 100.00
   - Customer name: "Test Sale"
   - Payment method: CASH
   - Click **Complete Sale** or **Finalize**

3. Sale should be sent to backend

### Verification 2: Check Backend Logs
On your backend server, check logs for:
```
Sale received and persisted successfully
Sale broadcasted to dashboard clients
```

Or use this curl to check if sale was saved:
```bash
curl -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  https://smarteq.shop/api/sales/latest/1
```

### Verification 3: Check Dashboard
1. Open sales dashboard: `https://smarteq.shop`
2. Login with your credentials
3. Look at "Today's Sales" view
4. Your test sale should appear at top of table

### Verification 4: Check UniCenta Logs
1. Open UniCenta's log file location (noted in Step 8)
2. Look for recent entries like:
   - "Sending sale to API..."
   - "API Response: 201"
   - Any error messages

---

## 🔍 Troubleshooting

### Issue 1: "Connection Failed" in Test
**Solution:**
1. Verify URL is exactly: `https://smarteq.shop/api/sales/submit`
2. Check internet connection on POS terminal
3. Check if firewall allows outbound HTTPS
4. Try with HTTP first (if server allows): `http://smarteq.shop/api/sales/submit`
5. Check backend server is running: `curl https://smarteq.shop/api/health`

### Issue 2: Sales Not Appearing on Dashboard
**Steps to Debug:**
1. Check UniCenta logs for API calls
2. Use curl to test API manually:
```bash
curl -i -X POST "https://smarteq.shop/api/sales/submit" \
  -H "Content-Type: application/json" \
  -d '{
    "saleId": "TEST-001",
    "totalAmount": 100.00,
    "itemsCount": 1,
    "paymentMethod": "CASH",
    "customerName": "Test",
    "phoneNumber": "254700000001",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "itemsJson": "[]"
  }'
```

3. Check backend logs for errors
4. Verify sale ID is unique (not duplicate)
5. Check database directly:
```sql
SELECT * FROM sales ORDER BY created_at DESC LIMIT 5;
```

### Issue 3: SSL Certificate Error
**Solution:**
1. Make sure URL uses HTTPS
2. If certificate error, try updating Java certificates
3. Or use HTTP endpoint if available (less secure)
4. Contact your IT admin to install certificate on terminal

### Issue 4: Timeout Errors
**Solution:**
1. Increase API timeout in UniCenta settings (if available)
2. Check network connectivity
3. Check if backend server is responding slowly
4. Check backend server logs for performance issues

### Issue 5: "Invalid JSON" Error
**Solution:**
1. Check itemsJson format is valid JSON
2. Make sure special characters are properly escaped
3. Check that all required fields are present
4. Use curl test to verify exact format

---

## 📋 Checklist Before Going Live

Before using in production, verify:

- [ ] API endpoint URL is correct: `https://smarteq.shop/api/sales/submit`
- [ ] Test connection succeeds
- [ ] Test sale sends successfully
- [ ] Sale appears on dashboard within 5 seconds
- [ ] Sale data is complete and accurate
- [ ] Logging is enabled for troubleshooting
- [ ] HTTPS certificate is valid (no SSL errors)
- [ ] Network connectivity is stable
- [ ] Backend server is running 24/7
- [ ] Database backups are configured
- [ ] Dashboard is accessible from your location

---

## 📱 Quick Reference

### API Endpoint
```
POST https://smarteq.shop/api/sales/submit
```

### Required Fields in Request
| Field | Type | Example | Required |
|-------|------|---------|----------|
| saleId | String | "SALE-001-20260126" | ✅ Yes |
| totalAmount | Number | 1500.00 | ✅ Yes |
| itemsCount | Integer | 2 | ✅ Yes |
| paymentMethod | String | "CASH" | ✅ Yes |
| customerName | String | "John Doe" | ❌ No |
| phoneNumber | String | "254700000001" | ❌ No |
| tillId | String | "TILL-001" | ✅ Yes |
| terminalId | String | "TERM-001" | ✅ Yes |
| operatorId | String | "OP-001" | ❌ No |
| itemsJson | String | "[{...}]" | ❌ No |

### Expected Response (Success)
```json
{
  "status": "SUCCESS",
  "timestamp": 1769435002677,
  "message": "Sale received and persisted successfully",
  "data": {
    "id": 2,
    "saleId": "TEST-SALE-003",
    "totalAmount": 1500.00,
    "status": "COMPLETED",
    "createdAt": "2026-01-26T16:43:21"
  }
}
```

### Expected HTTP Status Codes
| Code | Meaning | Action |
|------|---------|--------|
| 201 | Created (new sale) | ✅ Success - Sale saved |
| 200 | OK | ✅ Success - Duplicate sale (already saved) |
| 400 | Bad Request | ❌ Invalid data - check fields |
| 401 | Unauthorized | ❌ Check authentication |
| 500 | Server Error | ❌ Contact support |

---

## 🆘 Support Resources

### Logs Location
- **Windows**: `C:\UniCenta\logs\` or `C:\Program Files\UniCenta\logs\`
- **Linux**: `/opt/unicenta/logs/` or `~/.unicenta/logs/`
- **Mac**: `~/Library/UniCenta/logs/`

### Test API with Curl
Anytime you can test the API directly:
```bash
curl -i -X POST "https://smarteq.shop/api/sales/submit" \
  -H "Content-Type: application/json" \
  -d '{
    "saleId": "CURL-TEST-'$(date +%s)'",
    "totalAmount": 100.00,
    "itemsCount": 1,
    "paymentMethod": "CASH",
    "customerName": "Test User",
    "phoneNumber": "254700000001",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "itemsJson": "[]"
  }'
```

### Check Dashboard
Visit: `https://smarteq.shop`
- Login with your credentials
- View "Today's Sales" to see transmitted sales
- Check if sale appears within 5 seconds of submission

---

## 🎯 Summary

**Your API is ready to receive sales from UniCenta!**

1. ✅ Endpoint: `https://smarteq.shop/api/sales/submit`
2. ✅ Method: POST
3. ✅ Format: JSON
4. ✅ Authentication: Not required
5. ✅ Response: 201 Created (new) or 200 OK (duplicate)

**Configure UniCenta to point to this endpoint, and all sales will:**
- Be saved to database
- Broadcast to all connected dashboards in real-time
- Appear on your sales dashboard instantly

---

## 📞 Still Need Help?

If you encounter issues:
1. Check UniCenta logs (Step 8)
2. Test endpoint with curl
3. Check backend server logs
4. Verify internet connectivity
5. Check database has sales table
6. Verify WebSocket is connected on dashboard
