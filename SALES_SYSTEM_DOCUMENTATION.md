# Sales Management & Real-Time Dashboard System

**For Developers & Admins Only** - Secure remote tracking of POS sales with JWT authentication and real-time WebSocket updates.

---

## Overview

This system provides:
1. **Secure POS Sales Reception** - Desktop POS sends finalized sales via authenticated REST API
2. **Sales Storage** - All sales stored in MySQL database with full audit trail
3. **Real-Time Broadcasting** - New sales instantly pushed to all connected dashboards via WebSocket
4. **JWT Authentication** - Secure token-based access for dashboard users
5. **Dashboard Analytics** - View live sales, historical data, statistics, and trends

**Key Feature**: Completely independent from M-Pesa payment processing logic

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                      POS Terminal (Desktop)                      │
│              Sends completed sales JSON via HTTPS                │
└────────────────────────┬────────────────────────────────────────┘
                         │ POST /api/sales/receive
                         │ (Basic Auth)
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│              Spring Boot Backend (8085)                           │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │  Sales Controller                                        │   │
│  │  - Receive & validate sales                             │   │
│  │  - Store in MySQL                                       │   │
│  │  - Broadcast via WebSocket                              │   │
│  └──────────────────────────────────────────────────────────┘   │
│                                                                  │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │  Dashboard Controller (JWT Protected)                   │   │
│  │  - Get today's sales                                    │   │
│  │  - Get sales by till/date                               │   │
│  │  - Get statistics & trends                              │   │
│  └──────────────────────────────────────────────────────────┘   │
│                                                                  │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │  Auth Controller                                         │   │
│  │  - Login (generate JWT token)                            │   │
│  │  - Validate tokens                                       │   │
│  └──────────────────────────────────────────────────────────┘   │
│                                                                  │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │  WebSocket Handler                                       │   │
│  │  - Real-time sales broadcasts to dashboards             │   │
│  │  - Handles multiple concurrent connections              │   │
│  └──────────────────────────────────────────────────────────┘   │
│                                                                  │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │  MySQL Database                                          │   │
│  │  - users table (admins/developers)                       │   │
│  │  - sales table (finalized sales)                         │   │
│  └──────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────┘
         │                      │                      │
         │                      │                      │
         ▼ HTTP/HTTPS           ▼ HTTP/HTTPS          ▼ WebSocket
    ┌────────────┐          ┌────────────┐       ┌────────────┐
    │ POS Client │          │   Mobile   │       │   Laptop   │
    │(Dashboard) │          │ Dashboard  │       │ Dashboard  │
    └────────────┘          └────────────┘       └────────────┘
         JWT Auth                JWT Auth            WebSocket
                                                      Updates
```

---

## API Endpoints

### Authentication Endpoints

#### 1. Login
```
POST /api/auth/login
Content-Type: application/json

Request Body:
{
  "username": "admin",
  "password": "secure_password"
}

Response (200 OK):
{
  "status": "SUCCESS",
  "message": "Login successful",
  "data": {
    "token": "eyJhbGciOiJIUzUxMiJ9...",
    "tokenType": "Bearer",
    "username": "admin",
    "role": "ADMIN",
    "expiresIn": 86400000
  }
}

Response (401 Unauthorized):
{
  "error": "ERROR",
  "message": "Invalid username or password"
}
```

#### 2. Validate Token
```
GET /api/auth/validate
Authorization: Bearer <JWT_TOKEN>

Response (200 OK):
{
  "valid": true,
  "username": "admin",
  "role": "ADMIN"
}

Response (401 Unauthorized):
{
  "error": "ERROR",
  "message": "Invalid token"
}
```

---

### Sales Endpoints (POS)

#### 1. Receive Sale from POS
```
POST /api/sales/receive
Authorization: Basic dW5pY2VudGE6dW5pY2VudGExMjM=
Content-Type: application/json

Request Body:
{
  "saleId": "SALE-001-20240121-153045",
  "totalAmount": 5000.50,
  "itemsCount": 3,
  "paymentMethod": "CASH",
  "customerName": "John Doe",
  "phoneNumber": "254712345678",
  "tillId": "TILL-001",
  "terminalId": "TERM-001",
  "operatorId": "OP-001",
  "notes": "Customer paid in cash",
  "itemsJson": "[{\"name\":\"Item1\",\"qty\":1,\"price\":2000},{\"name\":\"Item2\",\"qty\":2,\"price\":1500}]"
}

Response (200 OK):
{
  "status": "SUCCESS",
  "message": "Sale stored successfully and broadcasted to dashboards",
  "data": {
    "id": 1,
    "saleId": "SALE-001-20240121-153045",
    "totalAmount": 5000.50,
    "itemsCount": 3,
    "paymentMethod": "CASH",
    "customerName": "John Doe",
    "phoneNumber": "254712345678",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "status": "COMPLETED",
    "createdAt": "2024-01-21T15:30:45",
    "updatedAt": "2024-01-21T15:30:45"
  }
}

Response (400 Bad Request):
{
  "status": "ERROR",
  "message": "Sale with ID SALE-001-20240121-153045 already exists"
}
```

---

### Dashboard Endpoints (JWT Protected)

All dashboard endpoints require JWT token in Authorization header:
```
Authorization: Bearer <JWT_TOKEN>
```

#### 1. Get Dashboard Summary
```
GET /api/dashboard/summary
Authorization: Bearer <JWT_TOKEN>

Response (200 OK):
{
  "status": "SUCCESS",
  "message": "Dashboard summary retrieved successfully",
  "data": {
    "date": "2024-01-21",
    "totalSales": 45,
    "totalAmount": 225000.50,
    "totalItems": 150,
    "paymentMethods": {
      "CASH": 30,
      "M_PESA": 15
    },
    "averageTransaction": 5000.01
  }
}
```

#### 2. Get Today's Sales
```
GET /api/dashboard/today
Authorization: Bearer <JWT_TOKEN>

Response (200 OK):
{
  "status": "SUCCESS",
  "message": "Today's sales retrieved successfully",
  "data": [
    {
      "id": 1,
      "saleId": "SALE-001-20240121-153045",
      "totalAmount": 5000.50,
      "itemsCount": 3,
      "paymentMethod": "CASH",
      "customerName": "John Doe",
      "phoneNumber": "254712345678",
      "tillId": "TILL-001",
      "createdAt": "2024-01-21T15:30:45"
    },
    ...
  ]
}
```

#### 3. Get Sales by Date Range
```
GET /api/dashboard/range?startDate=2024-01-01&endDate=2024-01-31
Authorization: Bearer <JWT_TOKEN>

Response (200 OK):
{
  "status": "SUCCESS",
  "message": "Sales for date range retrieved successfully",
  "data": [...]
}
```

#### 4. Get Live Sales (Real-time updates)
```
GET /api/dashboard/live?since=2024-01-21T10:30:00
Authorization: Bearer <JWT_TOKEN>

Response (200 OK):
{
  "status": "SUCCESS",
  "message": "Live sales retrieved successfully",
  "data": [...]
}
```

#### 5. Get Sales by Till
```
GET /api/dashboard/till/{tillId}?startDate=2024-01-01&endDate=2024-01-31
Authorization: Bearer <JWT_TOKEN>

Example:
GET /api/dashboard/till/TILL-001
```

#### 6. Get Sales Statistics
```
GET /api/dashboard/stats?startDate=2024-01-01&endDate=2024-01-31
Authorization: Bearer <JWT_TOKEN>

Response (200 OK):
{
  "status": "SUCCESS",
  "message": "Sales statistics retrieved successfully",
  "data": {
    "totalTransactions": 150,
    "totalAmount": 750000.00,
    "totalItems": 500,
    "averageTransaction": 5000.00,
    "paymentMethods": {
      "CASH": 100,
      "M_PESA": 50
    },
    "paymentMethodAmounts": {
      "CASH": 500000.00,
      "M_PESA": 250000.00
    }
  }
}
```

---

## WebSocket Real-Time Updates

### Connection
```javascript
// Connect to WebSocket
const ws = new WebSocket('ws://localhost:8085/ws/dashboard');

// Connection established
ws.onopen = function() {
    console.log('Connected to sales dashboard');
};

// Handle messages
ws.onmessage = function(event) {
    const message = JSON.parse(event.data);
    
    if (message.type === 'SALE_UPDATE') {
        console.log('New sale:', message.data);
        // Update UI with new sale
    }
};

// Connection closed
ws.onclose = function() {
    console.log('Disconnected from dashboard');
};
```

### Message Format (from server)
```json
{
  "type": "SALE_UPDATE",
  "data": {
    "id": 1,
    "saleId": "SALE-001-20240121-153045",
    "totalAmount": 5000.50,
    "itemsCount": 3,
    "paymentMethod": "CASH",
    "customerName": "John Doe",
    "phoneNumber": "254712345678",
    "tillId": "TILL-001",
    "terminalId": "TERM-001",
    "operatorId": "OP-001",
    "status": "COMPLETED",
    "createdAt": "2024-01-21T15:30:45",
    "updatedAt": "2024-01-21T15:30:45"
  }
}
```

---

## Dashboard Web Interface

Access at: `http://localhost:8085/dashboard`

### Features
- **Login**: Enter username and password to get JWT token
- **Real-time Updates**: WebSocket connection shows new sales instantly
- **Today's Summary**: Quick overview of today's transactions
- **Multiple Views**:
  - Today's Sales
  - Latest 50 Sales
  - Custom Date Range
  - By Till ID
- **Detailed Analytics**: Transaction count, amounts, payment methods
- **Pagination**: Browse large datasets with pagination controls

---

## Database Schema

### Users Table
```sql
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL (Bcrypt hashed),
    full_name VARCHAR(255),
    email VARCHAR(255) UNIQUE,
    role VARCHAR(50) NOT NULL (ADMIN, DEVELOPER),
    is_active BOOLEAN DEFAULT true,
    is_locked BOOLEAN DEFAULT false,
    failed_login_attempts INT DEFAULT 0,
    last_login DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

### Sales Table
```sql
CREATE TABLE sales (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sale_id VARCHAR(100) NOT NULL UNIQUE,
    total_amount DECIMAL(15, 2) NOT NULL,
    items_count INT NOT NULL,
    payment_method VARCHAR(50) NOT NULL,
    customer_name VARCHAR(255),
    phone_number VARCHAR(20),
    till_id VARCHAR(50) NOT NULL,
    terminal_id VARCHAR(50),
    operator_id VARCHAR(50),
    notes TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    items_json JSON,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    synced_at DATETIME
);
```

---

## Setup & Deployment

### 1. Database Setup
Run the schema.sql script to create tables:
```bash
mysql -u mpesa_user -p mpesa_cloud < src/main/resources/schema.sql
```

### 2. Create Admin User
```sql
INSERT INTO users (username, password, full_name, email, role, is_active)
VALUES (
  'admin',
  '$2a$10$...',  -- Bcrypt hash of 'admin_password'
  'Admin User',
  'admin@example.com',
  'ADMIN',
  true
);
```

### 3. Configure JWT Secret
Edit `application.properties`:
```properties
jwt.secret=your-very-secure-secret-key-min-32-characters-long
jwt.expiration=86400000  # 24 hours in milliseconds
```

### 4. Build & Run
```bash
# Maven build
mvn clean package

# Run application
java -jar target/mpesa-cloud-backend-1.0.0.jar
```

---

## POS Integration Example

### Python/uniCenta Integration
```python
import requests
import json
from datetime import datetime

class SalesUploader:
    def __init__(self, server_url, pos_username, pos_password):
        self.server_url = server_url
        self.pos_username = pos_username
        self.pos_password = pos_password
    
    def send_sale(self, sale_data):
        """Send completed sale to cloud backend"""
        
        endpoint = f"{self.server_url}/api/sales/receive"
        
        # Prepare sale payload
        payload = {
            "saleId": sale_data['receipt_id'],
            "totalAmount": float(sale_data['total']),
            "itemsCount": len(sale_data['items']),
            "paymentMethod": sale_data['payment_method'],
            "customerName": sale_data.get('customer_name', ''),
            "phoneNumber": sale_data.get('phone_number', ''),
            "tillId": sale_data['till_id'],
            "terminalId": sale_data['terminal_id'],
            "operatorId": sale_data['operator_id'],
            "itemsJson": json.dumps(sale_data['items'])
        }
        
        # Send with basic auth
        try:
            response = requests.post(
                endpoint,
                json=payload,
                auth=(self.pos_username, self.pos_password),
                timeout=10,
                verify=True  # Verify SSL certificate in production
            )
            
            if response.status_code == 200:
                result = response.json()
                return True, result['data']['id']
            else:
                error_msg = response.json().get('message', 'Unknown error')
                return False, error_msg
                
        except Exception as e:
            return False, str(e)

# Usage
uploader = SalesUploader(
    server_url="https://your-domain.com",
    pos_username="unicenta",
    pos_password="unicenta123"
)

sale = {
    'receipt_id': 'SALE-001-20240121-153045',
    'total': 5000.50,
    'items': [
        {'name': 'Item1', 'qty': 1, 'price': 2000},
        {'name': 'Item2', 'qty': 2, 'price': 1500}
    ],
    'payment_method': 'CASH',
    'customer_name': 'John Doe',
    'phone_number': '254712345678',
    'till_id': 'TILL-001',
    'terminal_id': 'TERM-001',
    'operator_id': 'OP-001'
}

success, result = uploader.send_sale(sale)
if success:
    print(f"Sale uploaded successfully. ID: {result}")
else:
    print(f"Error uploading sale: {result}")
```

---

## Security Considerations

1. **JWT Secret**: Change the default secret in production to a strong, random value
2. **HTTPS**: Always use HTTPS in production for API endpoints
3. **CORS**: Configure allowed origins in SecurityConfig
4. **Account Lockout**: Automatic account lock after 5 failed login attempts
5. **Password Hashing**: All passwords stored as Bcrypt hashes
6. **Token Expiration**: JWT tokens expire after 24 hours by default
7. **Database Credentials**: Use environment variables for sensitive credentials

---

## Troubleshooting

### WebSocket Connection Fails
- Check if WebSocket endpoint is accessible: `ws://localhost:8085/ws/dashboard`
- Verify firewall allows WebSocket connections
- Check browser console for errors

### JWT Token Expired
- User needs to login again to get new token
- Check server time synchronization

### Sales Not Appearing in Dashboard
- Verify POS is sending to correct endpoint
- Check basic auth credentials for POS
- Review server logs for validation errors
- Ensure WebSocket connections are active

### Database Connection Error
- Verify MySQL is running
- Check credentials in application.properties
- Ensure mpesa_cloud database exists
- Run schema.sql initialization script

---

## Support & Documentation

- API Documentation: See endpoints section above
- Database Schema: See schema.sql
- Frontend Code: dashboard.html, dashboard.css, dashboard.js
- For issues or questions, contact the development team

---

**Version**: 1.0.0  
**Last Updated**: January 2026  
**Status**: Production Ready
