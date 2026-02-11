# Production Database Setup Guide

## 🔴 Critical: Database Host Configuration - YOUR SETUP

The application is configured to connect to your database at **91.143.244.70:3306** with the credentials below.

---

## Your Production Database Details

```
Database Host: 91.143.244.70
Database Port: 3306
Database Name: mpesa_cloud
Username: mpesa_user
Password: Nyati254@Felix
```

---

## Setup Instructions for Your Server (91.143.244.70)

**Linux/Mac (SSH into 91.143.244.70):**
```bash
export DATABASE_URL="jdbc:mysql://91.143.244.70:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false"
export DB_USER="mpesa_user"
export DB_PASSWORD="Nyati254@Felix"
export JWT_SECRET="$(openssl rand -base64 32)"
export SPRING_PROFILES_ACTIVE="prod"

java -jar mpesa-cloud-backend-1.0.0.jar
```

**Windows PowerShell (if running on Windows server):**
```powershell
$env:DATABASE_URL = "jdbc:mysql://91.143.244.70:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false"
$env:DB_USER = "mpesa_user"
$env:DB_PASSWORD = "Nyati254@Felix"
$env:JWT_SECRET = "your-generated-secret-here"
$env:SPRING_PROFILES_ACTIVE = "prod"

java -jar mpesa-cloud-backend-1.0.0.jar
```

**Docker (Recommended for smarteq.shop):**
```bash
docker run -d \
  -e DATABASE_URL="jdbc:mysql://91.143.244.70:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false" \
  -e DB_USER="mpesa_user" \
  -e DB_PASSWORD="Nyati254@Felix" \
  -e JWT_SECRET="your-generated-secret-here" \
  -e SPRING_PROFILES_ACTIVE="prod" \
  -p 8085:8085 \
  mpesa-cloud-backend:1.0.0
```

---

## Step-by-Step Setup for 91.143.244.70

### 1. Verify MySQL is Running

**Linux/Mac:**
```bash
**Linux/Mac:**
```bash
mysql -h 91.143.244.70 -u mpesa_user -p -e "SELECT 1;" mpesa_cloud
```

Enter password: `Nyati254@Felix`

You should see:
```
+---+
| 1 |
+---+
| 1 |
+---+
```

### 2. Create the mpesa_cloud Database (if not exists)

```bash
mysql -h 91.143.244.70 -u root -p
CREATE DATABASE IF NOT EXISTS mpesa_cloud CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'mpesa_user'@'%' IDENTIFIED BY 'Nyati254@Felix';
GRANT ALL PRIVILEGES ON mpesa_cloud.* TO 'mpesa_user'@'%';
FLUSH PRIVILEGES;
EXIT;
```

### 3. Initialize Schema

Run the schema.sql file:
```bash
mysql -h 91.143.244.70 -u mpesa_user -p mpesa_cloud < schema.sql
```

Password: `Nyati254@Felix`

---

## Option 2: Remote Database

If you're using a managed database service instead:

---
`DATABASE_URL` | ✅ Yes | `jdbc:mysql://91.143.244.70:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false` | Already set ✓ |
| `DB_USER` | ✅ Yes | `mpesa_user` | Already set ✓ |
| `DB_PASSWORD` | ✅ Yes | `Nyati254@Felix` | Already set ✓ |
| `JWT_SECRET` | ✅ Yes | `your-generated-secret` | Generate with: `openssl rand -base64 32` |
| `SPRING_PROFILES_ACTIVE` | ❌ No | `prod` | Already set ✓
# Ubuntu/Debian
sudo apt-get install mysql-server

# CentOS/RHEL
sudo yum install mysql-server
```

**2. Start MySQL:**
```bash
sudo systemctl start mysql
sudo systemctl enable mysql
```

**3. Set up database and user:**
```bash
mysql -u root -p
CREATE DATABASE mpesa_cloud CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'mpesa_user'@'localhost' IDENTIFIED BY 'SecurePassword123!';
GRANT ALL PRIVILEGES ON mpesa_cloud.* TO 'mpesa_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

**4. Initialize schema:**
```bash
mysql -u mpesa_user -p mpesa_cloud < schema.sql
```

**5. Update environment variables:**
```bash
export DATABASE_URL="jdbc:mysql://localhost:3306/mpesa_cloud?useSSL=true&serverTimezone=UTC&allowPublicKeyRetrieval=false"
export DB_USER="mpesa_user"
export DB_PASSWORD="SecurePassword123!"
export JWT_SECRET="$(openssl rand -base64 32)"
export SPRING_PROFILES_ACTIVE="prod"

java -jar mpesa-cloud-backend-1.0.0.jar
```

---

## Environment Variables Reference

| Variable | Required | Default | Example |
|----------|----------|---------|---------|
| `DATABASE_URL` | ✅ Yes | `jdbc:mysql://localhost:3306/mpesa_cloud` | `jdbc:mysql://db.smarteq.shop:3306/mpesa_cloud?useSSL=true` |
| `DB_USER` | ✅ Yes | `mpesa_user` | `admin` |
| `DB_PASSWORD` | ✅ Yes | `Nyati254@Felix` | `YourSecurePass123!` |
| `JWT_SECRET` | ✅ Yes | `CHANGE_ME_IN_PRODUCTION_GENERATE_NEW_SECRET` | `base64-encoded-32-char-string` |
| `SPRING_PROFILES_ACTIVE` | ❌ No | `default` | `prod` |

---

## Verification Checklist

Before deploying to smarteq.shop:

- [ ] Database host is accessible from the application server
- [ ] Database `mpesa_cloud` exists
- [ ] MySQL is installed on 91.143.244.70 and running
- [ ] Database `mpesa_cloud` exists
- [ ] User `mpesa_user` exists with password `Nyati254@Felix`
- [ ] User `mpesa_user` has full privileges on `mpesa_cloud`
- [ ] `schema.sql` has been run to create all tables
- [ ] Database port 3306 is accessible from application server
- [ ] `SPRING_PROFILES_ACTIVE=prod` is set
- [ ] A new JWT_SECRET is generated: `openssl rand -base64 32`

## Testing Database Connection

Before starting the application:

```bash
# Test MySQL connectivity
mysql -h your-db-host -u mpesa_user -p -e "SELECT 1;" mpesa_cloud
 from application server
mysql -h 91.143.244.70 -u mpesa_user -p -e "SELECT 1;" mpesa_cloud

# Enter password: Nyati254@Felix# +---+
# | 1 |
# +---+
# | 1 |
# +---+
```

---

## Important: Default Development Credentials

**⚠️ For Development Only (NOT production):**
- Database: `localhost:3306`
- User: `mpesa_user`
- Password: `Nyati254@Felix`
For Production (smarteq.shop):**
- Database: `91.143.244.70:3306`
- User: `mpesa_user`
- Password: `Nyati254@Felix`ment variables
- Never commit real passwords to git
- Generate a new strong JWT_SECRET: `openssl rand -base64 32`

---

## Troubleshooting on 91.143.244.70**
- Check MySQL service is running: `systemctl status mysql`
- Verify MySQL listens on 3306: `netstat -tulpn | grep 3306`
- Check firewall allows port 3306

**Error: Access denied for mpesa_user**
- Verify credentials are correct
- Ensure user exists: `mysql -h 91.143.244.70 -u root -p -e "SELECT * FROM mysql.user WHERE User='mpesa_user';"`
- Reset user permissions: `GRANT ALL PRIVILEGES ON mpesa_cloud.* TO 'mpesa_user'@'%'; FLUSH PRIVILEGES;`

**Error: Database `mpesa_cloud` doesn't exist**
- Create it: `CREATE DATABASE mpesa_cloud CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`
- Run schema: `mysql -h 91.143.244.70 -u mpesa_user -p mpesa_cloud < schema.sql`oud'**
- Check the DATABASE_URL has the correct database name
- Must be `mpesa_cloud` (lowercase)

---

## Next Steps

1. ✅ Set up your production database (AWS RDS, Azure, DigitalOcean, or local MySQL)
2. ✅ Run `schema.sql` to initialize tables
3. ✅ Generate new JWT_SECRET: `openssl rand -base64 32`
4. ✅ Set environment variables
5. ✅ Run: `java -jar mpesa-cloud-backend-1.0.0.jar`
6. ✅ Access dashboard at: `https://smarteq.shop:8085`

