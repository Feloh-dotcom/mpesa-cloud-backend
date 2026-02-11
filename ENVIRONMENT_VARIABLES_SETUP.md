# Environment Variables Configuration Guide

## 🔐 Required Environment Variables for Production

Before deploying to production, set these environment variables on your production server:

### Database Configuration
```bash
export DATABASE_URL="jdbc:mysql://your-database-host:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false"
export DB_USER="mpesa_user"
export DB_PASSWORD="your-secure-database-password"  # MUST change from default!
```

### JWT Security
```bash
# Generate a secure JWT secret with:
# openssl rand -base64 32
export JWT_SECRET="your-secure-256-bit-base64-encoded-key"  # MUST change from default!
```

### Spring Security Credentials
```bash
export SPRING_SECURITY_USER_NAME="admin"
export SPRING_SECURITY_USER_PASSWORD="your-secure-admin-password"  # MUST change from default!
```

### Spring Profile
```bash
export SPRING_PROFILES_ACTIVE="prod"
```

### Application Port (Optional)
```bash
export SERVER_PORT="8085"
```

---

## 📋 Step-by-Step Setup

### 1. Generate Secure JWT Secret
```bash
# On any system with OpenSSL installed:
openssl rand -base64 32

# Example output:
# abc123def456ghi789jkl012mno345pqr567stu==
```

### 2. Create Database User (if not existing)
```bash
mysql -u root -p

CREATE USER IF NOT EXISTS 'mpesa_user'@'localhost' IDENTIFIED BY 'your-new-secure-password';
GRANT ALL PRIVILEGES ON mpesa_cloud.* TO 'mpesa_user'@'localhost';
FLUSH PRIVILEGES;
```

### 3. Set Environment Variables (Linux/Mac)

#### Option A: In Shell Profile (~/.bashrc or ~/.zshrc)
```bash
# Add these lines to ~/.bashrc or ~/.zshrc
export DATABASE_URL="jdbc:mysql://localhost:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false"
export DB_USER="mpesa_user"
export DB_PASSWORD="your-secure-database-password"
export JWT_SECRET="abc123def456ghi789jkl012mno345pqr567stu=="
export SPRING_SECURITY_USER_NAME="admin"
export SPRING_SECURITY_USER_PASSWORD="your-secure-admin-password"
export SPRING_PROFILES_ACTIVE="prod"

# Reload the shell profile:
source ~/.bashrc  # or: source ~/.zshrc
```

#### Option B: In Systemd Service File
Create `/etc/systemd/system/mpesa-cloud.service`:
```ini
[Unit]
Description=M-Pesa Cloud Backend Service
After=network.target mysql.service

[Service]
Type=simple
User=app-user
WorkingDirectory=/opt/mpesa-cloud

# Environment variables
Environment="DATABASE_URL=jdbc:mysql://localhost:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false"
Environment="DB_USER=mpesa_user"
Environment="DB_PASSWORD=your-secure-database-password"
Environment="JWT_SECRET=abc123def456ghi789jkl012mno345pqr567stu=="
Environment="SPRING_SECURITY_USER_NAME=admin"
Environment="SPRING_SECURITY_USER_PASSWORD=your-secure-admin-password"
Environment="SPRING_PROFILES_ACTIVE=prod"

ExecStart=/usr/bin/java -jar /opt/mpesa-cloud/mpesa-cloud-backend-1.0.0.jar

Restart=always
RestartSec=10
StandardOutput=journal
StandardError=journal

[Install]
WantedBy=multi-user.target
```

Then enable and start:
```bash
sudo systemctl daemon-reload
sudo systemctl enable mpesa-cloud
sudo systemctl start mpesa-cloud
```

#### Option C: In .env File (with Spring Cloud)
Create `/opt/mpesa-cloud/.env`:
```bash
DATABASE_URL=jdbc:mysql://localhost:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false
DB_USER=mpesa_user
DB_PASSWORD=your-secure-database-password
JWT_SECRET=abc123def456ghi789jkl012mno345pqr567stu==
SPRING_SECURITY_USER_NAME=admin
SPRING_SECURITY_USER_PASSWORD=your-secure-admin-password
SPRING_PROFILES_ACTIVE=prod
```

Then load before running:
```bash
source /opt/mpesa-cloud/.env
java -jar /opt/mpesa-cloud/mpesa-cloud-backend-1.0.0.jar
```

### 4. Set Environment Variables (Windows)

#### PowerShell
```powershell
$env:DATABASE_URL = "jdbc:mysql://localhost:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false"
$env:DB_USER = "mpesa_user"
$env:DB_PASSWORD = "your-secure-database-password"
$env:JWT_SECRET = "abc123def456ghi789jkl012mno345pqr567stu=="
$env:SPRING_SECURITY_USER_NAME = "admin"
$env:SPRING_SECURITY_USER_PASSWORD = "your-secure-admin-password"
$env:SPRING_PROFILES_ACTIVE = "prod"

# Then run:
java -jar mpesa-cloud-backend-1.0.0.jar
```

#### System Environment Variables (GUI)
1. Press `Win + X` → Choose "System"
2. Click "Advanced system settings"
3. Click "Environment Variables"
4. Under "User variables" click "New"
5. Add each variable:
   - `DATABASE_URL`: your-value
   - `DB_USER`: mpesa_user
   - `DB_PASSWORD`: your-secure-password
   - `JWT_SECRET`: your-base64-key
   - `SPRING_SECURITY_USER_NAME`: admin
   - `SPRING_SECURITY_USER_PASSWORD`: your-password
   - `SPRING_PROFILES_ACTIVE`: prod

### 5. Set Environment Variables (Docker)

If containerized, pass via environment flags:
```bash
docker run \
  -e DATABASE_URL="jdbc:mysql://mysql:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC" \
  -e DB_USER="mpesa_user" \
  -e DB_PASSWORD="your-secure-database-password" \
  -e JWT_SECRET="abc123def456ghi789jkl012mno345pqr567stu==" \
  -e SPRING_SECURITY_USER_NAME="admin" \
  -e SPRING_SECURITY_USER_PASSWORD="your-secure-admin-password" \
  -e SPRING_PROFILES_ACTIVE="prod" \
  -p 8085:8085 \
  mpesa-cloud-backend:1.0.0
```

Or in docker-compose.yml:
```yaml
version: '3.8'
services:
  app:
    image: mpesa-cloud-backend:1.0.0
    environment:
      DATABASE_URL: jdbc:mysql://mysql:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC
      DB_USER: mpesa_user
      DB_PASSWORD: your-secure-database-password
      JWT_SECRET: abc123def456ghi789jkl012mno345pqr567stu==
      SPRING_SECURITY_USER_NAME: admin
      SPRING_SECURITY_USER_PASSWORD: your-secure-admin-password
      SPRING_PROFILES_ACTIVE: prod
    ports:
      - "8085:8085"
```

---

## ✅ Verification

After setting environment variables, verify they're loaded:

### Linux/Mac
```bash
# Check single variable:
echo $JWT_SECRET

# Check all mpesa-related variables:
env | grep -i mpesa
env | grep -i jwt
env | grep -i spring
```

### Windows PowerShell
```powershell
# Check single variable:
$env:JWT_SECRET

# Check all environment variables:
Get-ChildItem Env: | Where-Object {$_.Name -like "*JWT*"}
```

---

## 🔑 Password Security Guidelines

### Generate Secure Passwords
```bash
# Option 1: Using openssl
openssl rand -base64 32

# Option 2: Using Python
python3 -c "import secrets; print(secrets.token_urlsafe(32))"

# Option 3: Using `/dev/urandom` (Linux)
head -c 32 /dev/urandom | base64

# Requirement: Minimum 12 characters, mix of uppercase, lowercase, numbers, special chars
```

### Examples (Change these immediately!)
- ❌ Default Admin: Nyati254@
- ❌ Default Developer: Nyati254@Felix
- ❌ Default Database: Nyati254@Felix
- ✅ Secure: T#mK9$xL@pQ2vWbN8jH4zR6yE1oS3fG

---

## 🚨 Important Security Notes

1. **NEVER commit environment variables to Git**
2. **NEVER hardcode secrets in application.properties**
3. **NEVER share environment variable values in logs**
4. **ALWAYS use strong passwords (min 12 chars)**
5. **ALWAYS rotate secrets regularly (every 6 months)**
6. **ALWAYS use HTTPS in production (useSSL=true)**
7. **ALWAYS restrict database access to app server IP only**

---

## 🆘 Troubleshooting

### Application Still Using Defaults
1. Verify environment variables are set: `env | grep JWT_SECRET`
2. Restart application after setting variables
3. Check application logs for "Using property" messages
4. Verify Spring profile is "prod": `echo $SPRING_PROFILES_ACTIVE`

### "Unknown database" Error
1. Check DATABASE_URL format is correct
2. Verify MySQL is running: `systemctl status mysql`
3. Test connection: `mysql -h [host] -u [user] -p [password] mpesa_cloud`

### "JWT Secret not configured" Error
1. Verify JWT_SECRET is set: `echo $JWT_SECRET`
2. JWT_SECRET should be base64 encoded (no spaces)
3. Minimum length: 32 characters recommended

---

**Last Updated**: January 23, 2026
**Application Version**: 1.0.0
