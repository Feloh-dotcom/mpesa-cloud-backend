-- =====================================================
-- M-Pesa Cloud Backend Database Initialization Script
-- =====================================================
-- This script initializes the MySQL database for M-Pesa integration
-- with uniCenta POS

-- =====================================================
-- Create Database
-- =====================================================
CREATE DATABASE IF NOT EXISTS mpesa_cloud CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- =====================================================
-- Create User and Grant Privileges
-- =====================================================
CREATE USER IF NOT EXISTS 'mpesa_user'@'localhost' IDENTIFIED BY 'Nyati254@Felix';
GRANT ALL PRIVILEGES ON mpesa_cloud.* TO 'mpesa_user'@'localhost';
FLUSH PRIVILEGES;

-- =====================================================
-- Switch to database
-- =====================================================
USE mpesa_cloud;

-- =====================================================
-- Create Payment Table
-- =====================================================
-- Main table for storing M-Pesa payment confirmations
CREATE TABLE IF NOT EXISTS payment (
    receipt_number VARCHAR(255) PRIMARY KEY COMMENT 'Unique M-Pesa receipt number',
    amount DECIMAL(15, 2) NOT NULL COMMENT 'Payment amount',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Payment timestamp',
    customer_name VARCHAR(255) COMMENT 'Customer name',
    phone_number VARCHAR(255) COMMENT 'Customer phone number (format: 254XXXXXXXXX)',
    status VARCHAR(255) DEFAULT 'PENDING' COMMENT 'Payment status: PENDING, CONFIRMED, FAILED',
    till_number VARCHAR(255) COMMENT 'uniCenta POS till number',
    
    INDEX idx_till_number (till_number) COMMENT 'Index for till-based queries',
    INDEX idx_phone_number (phone_number) COMMENT 'Index for customer lookup',
    INDEX idx_status (status) COMMENT 'Index for status filtering',
    INDEX idx_created_at (created_at) COMMENT 'Index for date range queries'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Stores M-Pesa payment confirmations';

-- =====================================================
-- Create Transaction Log Table (Optional)
-- =====================================================
-- Useful for audit trail and debugging
CREATE TABLE IF NOT EXISTS transaction_log (
    id INT AUTO_INCREMENT PRIMARY KEY COMMENT 'Unique transaction log ID',
    receipt_number VARCHAR(255) COMMENT 'M-Pesa receipt number',
    event_type VARCHAR(100) COMMENT 'Event: INITIATED, CONFIRMED, FAILED, WEBHOOK',
    event_data JSON COMMENT 'Event data in JSON format',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Log timestamp',
    
    INDEX idx_receipt_number (receipt_number),
    INDEX idx_event_type (event_type),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Transaction log for audit trail';

-- =====================================================
-- Create WebSocket Session Tracking (Optional)
-- =====================================================
-- Track connected POS terminals
CREATE TABLE IF NOT EXISTS websocket_sessions (
    session_id VARCHAR(255) PRIMARY KEY,
    till_number VARCHAR(255),
    connected_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    last_activity DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_till_number (till_number),
    INDEX idx_connected_at (connected_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='WebSocket session tracking';

-- =====================================================
-- Create Users Table
-- =====================================================
-- Admin and Developer users for dashboard access
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Unique user ID',
    username VARCHAR(100) NOT NULL UNIQUE COMMENT 'Username for login',
    password VARCHAR(255) NOT NULL COMMENT 'Bcrypt hashed password',
    full_name VARCHAR(255) COMMENT 'User full name',
    email VARCHAR(255) UNIQUE COMMENT 'User email address',
    role VARCHAR(50) NOT NULL COMMENT 'User role: ADMIN, DEVELOPER',
    is_active BOOLEAN DEFAULT true COMMENT 'Account active status',
    is_locked BOOLEAN DEFAULT false COMMENT 'Account locked status',
    failed_login_attempts INT DEFAULT 0 COMMENT 'Failed login attempts counter',
    last_login DATETIME COMMENT 'Last login timestamp',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Account creation timestamp',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update timestamp',
    
    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_role (role),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Admin and developer users for authentication';

-- =====================================================
-- Create Sales Table
-- =====================================================
-- Stores finalized sales from POS terminals
CREATE TABLE IF NOT EXISTS sales (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Unique sales record ID',
    sale_id VARCHAR(100) NOT NULL UNIQUE COMMENT 'Unique sale ID from POS',
    total_amount DECIMAL(15, 2) NOT NULL COMMENT 'Total sale amount',
    items_count INT NOT NULL COMMENT 'Number of items in sale',
    payment_method VARCHAR(50) NOT NULL COMMENT 'Payment method: CASH, M_PESA, CARD, etc.',
    customer_name VARCHAR(255) COMMENT 'Customer name',
    phone_number VARCHAR(20) COMMENT 'Customer phone number',
    till_id VARCHAR(50) NOT NULL COMMENT 'POS till ID',
    terminal_id VARCHAR(50) COMMENT 'Terminal/Register ID',
    operator_id VARCHAR(50) COMMENT 'POS operator ID',
    notes TEXT COMMENT 'Sale notes/remarks',
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' COMMENT 'Sale status: PENDING, COMPLETED, SYNCED',
    items_json JSON COMMENT 'Line items in JSON format',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Sale timestamp',
    received_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'When sale was received at API',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update timestamp',
    synced_at DATETIME COMMENT 'When sale was synced to dashboard',
    
    INDEX idx_created_at (created_at DESC),
    INDEX idx_status (status),
    INDEX idx_till_id (till_id),
    INDEX idx_payment_method (payment_method),
    INDEX idx_sale_id (sale_id),
    INDEX idx_operator_id (operator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Finalized sales from POS terminals';

-- =====================================================
-- Create Sales Audit Trail Table
-- =====================================================
-- Maintains complete audit trail of all sales changes
CREATE TABLE IF NOT EXISTS sales_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Unique audit record ID',
    sale_id VARCHAR(100) NOT NULL COMMENT 'Reference to sales.sale_id',
    sales_id BIGINT COMMENT 'Foreign key to sales.id',
    action VARCHAR(50) NOT NULL COMMENT 'Action: CREATED, UPDATED, DUPLICATE_RECEIVED, RECEIVED_LATE',
    old_status VARCHAR(20) COMMENT 'Previous status (for UPDATED)',
    new_status VARCHAR(20) COMMENT 'New status (for UPDATED)',
    changed_by VARCHAR(100) DEFAULT 'SYSTEM' COMMENT 'User or system that made the change',
    change_reason VARCHAR(255) COMMENT 'Reason for the change',
    total_amount DECIMAL(15, 2) COMMENT 'Sale amount at time of audit',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'When the action was performed',
    source_ip_address VARCHAR(45) COMMENT 'IP address of source (if from API)',
    request_timestamp DATETIME COMMENT 'Timestamp when request was received at API',
    processing_time_ms INT COMMENT 'Time taken to process in milliseconds',
    
    INDEX idx_audit_sale_id (sale_id),
    INDEX idx_audit_sales_id (sales_id),
    INDEX idx_audit_action (action),
    INDEX idx_audit_created_at (created_at DESC),
    FOREIGN KEY (sales_id) REFERENCES sales(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Audit trail for all sales transactions';

-- =====================================================
-- Create Devices Table
-- =====================================================
-- Master registry of all POS terminals/devices
CREATE TABLE IF NOT EXISTS devices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Unique device ID',
    till_id VARCHAR(50) NOT NULL UNIQUE COMMENT 'Till number (unique identifier)',
    terminal_id VARCHAR(50) NOT NULL COMMENT 'Physical terminal ID',
    device_name VARCHAR(255) COMMENT 'Device name/label',
    location VARCHAR(255) COMMENT 'Physical location/branch',
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' COMMENT 'Device status: ACTIVE, INACTIVE, MAINTENANCE, DECOMMISSIONED',
    last_ip_address VARCHAR(45) COMMENT 'Last known IP address',
    is_connected BOOLEAN NOT NULL DEFAULT false COMMENT 'Current connection status',
    last_connected_at DATETIME COMMENT 'Last connection timestamp',
    device_version VARCHAR(100) COMMENT 'Firmware/software version',
    config_json JSON COMMENT 'Device configuration in JSON',
    notes TEXT COMMENT 'Device notes',
    total_transactions BIGINT NOT NULL DEFAULT 0 COMMENT 'Total transactions processed',
    total_sales_amount DECIMAL(15, 2) NOT NULL DEFAULT 0 COMMENT 'Total sales amount',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Registration timestamp',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Last update timestamp',
    
    INDEX idx_devices_till_id (till_id),
    INDEX idx_devices_terminal_id (terminal_id),
    INDEX idx_devices_status (status),
    INDEX idx_devices_is_connected (is_connected),
    INDEX idx_devices_created_at (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Master registry of POS devices/terminals';

-- =====================================================
-- Stored Procedure: Get Payment History for Till
-- =====================================================
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS get_till_payments(
    IN p_till_number VARCHAR(255),
    IN p_days INT
)
BEGIN
    SELECT 
        receipt_number,
        amount,
        phone_number,
        customer_name,
        status,
        created_at
    FROM payment
    WHERE till_number = p_till_number
        AND created_at >= DATE_SUB(NOW(), INTERVAL p_days DAY)
    ORDER BY created_at DESC;
END//
DELIMITER ;

-- =====================================================
-- Stored Procedure: Daily Payment Summary
-- =====================================================
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS get_daily_summary(
    IN p_till_number VARCHAR(255),
    IN p_date DATE
)
BEGIN
    SELECT 
        till_number,
        COUNT(*) as transaction_count,
        SUM(amount) as total_amount,
        AVG(amount) as avg_amount,
        COUNT(CASE WHEN status = 'CONFIRMED' THEN 1 END) as confirmed_count,
        COUNT(CASE WHEN status = 'FAILED' THEN 1 END) as failed_count
    FROM payment
    WHERE till_number = p_till_number
        AND DATE(created_at) = p_date
    GROUP BY till_number;
END//
DELIMITER ;

-- =====================================================
-- Create View: Payment Summary By Till
-- =====================================================
CREATE OR REPLACE VIEW vw_till_payment_summary AS
SELECT 
    till_number,
    COUNT(*) as total_transactions,
    SUM(CASE WHEN status = 'CONFIRMED' THEN 1 ELSE 0 END) as confirmed,
    SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END) as failed,
    SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) as pending,
    SUM(amount) as total_amount,
    AVG(amount) as avg_amount,
    MIN(created_at) as first_transaction,
    MAX(created_at) as last_transaction
FROM payment
GROUP BY till_number;

-- =====================================================
-- Verify Installation
-- =====================================================
SELECT 'Database initialization completed successfully!' as status;
SELECT COUNT(*) as table_count FROM information_schema.tables WHERE table_schema = 'mpesa_cloud';
