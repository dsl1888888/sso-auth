# SSO Auth Service - Spring Boot 3.5 + Redis

A complete **Single Sign-On (SSO) authentication service** built with Spring Boot 3.5, Java 21, and Redis. Multiple microservices can share the same login session without needing separate logins.

## 📋 Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Installation & Setup](#installation--setup)
- [API Endpoints](#api-endpoints)
- [Basic Invoke Tests](#basic-invoke-tests)
- [How It Works](#how-it-works)
- [Integration with Other Services](#integration-with-other-services)
- [Environment Variables](#environment-variables)
- [Service Management](#service-management)
- [Troubleshooting](#troubleshooting)
- [Security Considerations](#security-considerations)

---

## 🎯 Overview

This SSO service provides centralized authentication for distributed microservices. Instead of each service managing its own authentication, they all delegate to this central service.

**Key Benefit:** User logs in once, gets a JWT token, and can access all connected services without logging in again.

---

## 🏗️ Architecture

```
┌─────────────────┐
│   Client App    │
└────────┬────────┘
         │ Login
         ↓
┌─────────────────────────┐
│  SSO Auth Service       │
│  (Spring Boot 3.5)      │
│  - JWT Token Generation │
│  - User Authentication  │
└────────┬────────────────┘
         │
         ↓
    ┌─────────┐
    │  Redis  │
    │ (Token  │
    │ Storage)│
    └─────────┘
         │
    ┌────┴────┬─────────┬──────────┐
    ↓         ↓         ↓          ↓
┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐
│Service │ │Service │ │Service │ │Service │
│   1    │ │   2    │ │   3    │ │   4    │
│(verify │ │(verify │ │(verify │ │(verify │
│token)  │ │token)  │ │token)  │ │token)  │
└────────┘ └────────┘ └────────┘ └────────┘
```

---

## ✨ Features

- ✅ **JWT Token-Based Authentication** - Secure token generation and validation
- ✅ **Redis Token Storage** - Fast, distributed token management
- ✅ **Auto-Expiring Tokens** - Configurable token expiration (default: 24 hours)
- ✅ **Refresh Tokens** - Get new tokens without re-login
- ✅ **Token Verification** - Other services can verify tokens
- ✅ **Role-Based Access** - Support for user roles (ADMIN, USER)
- ✅ **Stateless & Scalable** - Multiple instances can run behind a load balancer
- ✅ **Docker Support** - Docker Compose included for easy deployment
- ✅ **Health Checks** - Built-in health check endpoints
- ✅ **User Sessions** - Store user info in Redis during session

---

## 🛠️ Tech Stack

| Component | Version |
|-----------|---------|
| **Java** | 21 (LTS) |
| **Spring Boot** | 3.5.0 |
| **Spring Data Redis** | 3.5.0 |
| **JWT (JJWT)** | 0.12.3 |
| **Redis** | 7.0+ |
| **Maven** | 3.8+ |
| **Docker** | Latest |

---

## 📁 Project Structure

```
sso-auth/
├── pom.xml                                  # Maven dependencies
├── Dockerfile                               # Multi-stage Docker build
├── docker-compose.yml                       # Docker Compose setup
├── .dockerignore                            # Docker ignore rules
├── README.md                                # This file
├── SCRIPTS_README.md                        # Linux scripts documentation
├── API_DOCUMENTATION.md                     # Detailed API docs
├── API_DOCUMENTATION.md                     # API reference
│
├── src/main/java/com/example/
│   ├── SsoAuthApplication.java              # Main Spring Boot application
│   │
│   ├── controller/
│   │   └── AuthController.java              # REST API endpoints
│   │
│   ├── service/
│   │   ├── TokenService.java                # Redis token management
│   │   └── UserService.java                 # User authentication logic
│   │
│   ├── security/
│   │   └── JwtTokenProvider.java            # JWT token generation/validation
│   │
│   ├── model/
│   │   ├── User.java                        # User entity
│   │   └── AuthToken.java                   # Token response model
│   │
│   ├── dto/
│   │   ├── LoginRequest.java                # Login request DTO
│   │   └── LoginResponse.java               # Login response DTO
│   │
│   └── config/
│       └── RedisConfig.java                 # Redis configuration
│
└── src/main/resources/
    └── application.yml                      # Application properties

Linux Scripts:
├── deploy.sh                                # One-command deployment
├── install-dependencies.sh                  # Install Java, Maven, Redis
├── setup-autostart.sh                       # Configure systemd auto-start
├── sso-control.sh                           # Service control script
├── health-check.sh                          # Monitor service health
└── backup-redis.sh                          # Backup Redis data
```

---

## 📦 Prerequisites

### Option 1: Docker (Recommended)
- Docker 20.10+
- Docker Compose 2.0+

### Option 2: Local Development
- Java 21 JDK
- Maven 3.8+
- Redis 7.0+

---

## 🚀 Installation & Setup

### Option 1: Quick Start with Docker (Easiest)

```bash
# Clone or extract the project
cd sso-auth

# Start with Docker Compose
docker-compose up --pull always
```

**Output:**
```
redis        | Ready to accept connections
auth-service | Started SsoAuthApplication
```

Access the application at: **http://localhost:8080**

---

### Option 2: Local Development Setup

#### Step 1: Install Java 21
```bash
# Ubuntu/Debian
sudo apt-get install openjdk-21-jdk-headless

# macOS
brew install openjdk@21

# Verify
java -version
```

#### Step 2: Install Maven
```bash
# Ubuntu/Debian
sudo apt-get install maven

# macOS
brew install maven

# Verify
mvn -version
```

#### Step 3: Install and Start Redis
```bash
# Ubuntu/Debian
sudo apt-get install redis-server
sudo systemctl start redis-server

# macOS
brew install redis
redis-server

# Verify
redis-cli ping
# Output: PONG
```

#### Step 4: Build and Run Application
```bash
# Navigate to project directory
cd sso-auth

# Build the project
mvn clean install

# Run the application
mvn spring-boot:run
```

**Output:**
```
Started SsoAuthApplication in 3.5 seconds
Listening on port 8080
```

---

### Option 3: Ubuntu Auto-Start (Production)

```bash
cd sso-auth

# Make scripts executable
chmod +x *.sh

# One-command deployment
sudo bash deploy.sh
```

This will:
1. Install Java 21, Maven, and Redis
2. Build the application
3. Setup systemd service for auto-start on reboot
4. Start the service

---

## 📡 API Endpoints

### 1️⃣ Login
**Generate JWT token**

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "admin123"
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "username": "admin",
    "role": "ADMIN",
    "expiresIn": 86400000,
    "issuedAt": 1704067200000
  },
  "timestamp": 1704067200000
}
```

---

### 2️⃣ Verify Token
**Check if token is valid (for other services)**

```http
POST /api/auth/verify
Authorization: Bearer <token>
```

**Response (200 OK):**
```json
{
  "valid": true,
  "username": "admin",
  "role": "ADMIN",
  "email": "admin@example.com"
}
```

---

### 3️⃣ Get Current User
**Get logged-in user information**

```http
GET /api/auth/me
Authorization: Bearer <token>
```

**Response (200 OK):**
```json
{
  "id": 1,
  "username": "admin",
  "email": "admin@example.com",
  "role": "ADMIN"
}
```

---

### 4️⃣ Refresh Token
**Get new token without re-login**

```http
POST /api/auth/refresh
Authorization: Bearer <token>
```

**Response (200 OK):**
```json
{
  "success": true,
  "message": "Token refreshed",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "username": "admin",
    "role": "ADMIN",
    "expiresIn": 86400000,
    "issuedAt": 1704067200000
  },
  "timestamp": 1704067200000
}
```

---

### 5️⃣ Logout
**Invalidate token and end session**

```http
POST /api/auth/logout
Authorization: Bearer <token>
```

**Response (200 OK):**
```json
{
  "message": "Logout successful"
}
```

---

## 🧪 Basic Invoke Tests

### Setup Test Environment

First, make sure the service is running:

```bash
# With Docker
docker-compose up

# Or locally
mvn spring-boot:run
```

Service will be available at: **http://localhost:8080**

---

### Test 1: Login and Get Token

```bash
# Login with default credentials
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "admin123"
  }'
```

**Expected Output:**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9.eyJyb2xlIjoiQURNSU4iLCJzdWIiOiJhZG1pbiIsImlhdCI6MTcwNDA2NzIwMCwiZXhwIjoxNzA0MTUzNjAwfQ.xxx...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9.xxx...",
    "username": "admin",
    "role": "ADMIN",
    "expiresIn": 86400000,
    "issuedAt": 1704067200000
  },
  "timestamp": 1704067200000
}
```

**Copy the token value for next tests**

---

### Test 2: Verify Token

```bash
# Replace <TOKEN> with the token from Test 1
TOKEN="eyJhbGciOiJIUzI1NiJ9.xxx..."

curl -X POST http://localhost:8080/api/auth/verify \
  -H "Authorization: Bearer $TOKEN"
```

**Expected Output:**
```json
{
  "valid": true,
  "username": "admin",
  "role": "ADMIN",
  "email": "admin@example.com"
}
```

---

### Test 3: Get Current User Info

```bash
# Use the same token
TOKEN="eyJhbGciOiJIUzI1NiJ9.xxx..."

curl -X GET http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer $TOKEN"
```

**Expected Output:**
```json
{
  "id": 1,
  "username": "admin",
  "email": "admin@example.com",
  "role": "ADMIN"
}
```

---

### Test 4: Login as Regular User

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "user",
    "password": "user123"
  }'
```

**Expected Output:**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
    "username": "user",
    "role": "USER",
    "expiresIn": 86400000,
    "issuedAt": 1704067200000
  },
  "timestamp": 1704067200000
}
```

---

### Test 5: Invalid Login

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "wrongpassword"
  }'
```

**Expected Output (401 Unauthorized):**
```json
{
  "success": false,
  "message": "Invalid password",
  "data": null
}
```

---

### Test 6: Test with Invalid Token

```bash
curl -X POST http://localhost:8080/api/auth/verify \
  -H "Authorization: Bearer invalid_token_here"
```

**Expected Output (401 Unauthorized):**
```json
{
  "valid": false,
  "message": "Invalid token"
}
```

---

### Test 7: Missing Authorization Header

```bash
curl -X GET http://localhost:8080/api/auth/me
```

**Expected Output (401 Unauthorized):**
```json
{
  "error": "Unauthorized"
}
```

---

### Test 8: Refresh Token

```bash
# Use the refreshToken from Test 1 login response
REFRESH_TOKEN="eyJhbGciOiJIUzI1NiJ9.xxx..."

curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Authorization: Bearer $REFRESH_TOKEN"
```

**Expected Output:**
```json
{
  "success": true,
  "message": "Token refreshed",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9.xxx...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9.xxx...",
    "username": "admin",
    "role": "ADMIN",
    "expiresIn": 86400000,
    "issuedAt": 1704067200000
  },
  "timestamp": 1704067200000
}
```

---

### Test 9: Logout

```bash
TOKEN="eyJhbGciOiJIUzI1NiJ9.xxx..."

curl -X POST http://localhost:8080/api/auth/logout \
  -H "Authorization: Bearer $TOKEN"
```

**Expected Output:**
```json
{
  "message": "Logout successful"
}
```

---

### Test 10: Verify Token After Logout (Should Fail)

```bash
TOKEN="eyJhbGciOiJIUzI1NiJ9.xxx..."

curl -X POST http://localhost:8080/api/auth/verify \
  -H "Authorization: Bearer $TOKEN"
```

**Expected Output (401 Unauthorized):**
```json
{
  "valid": false,
  "message": "Token not found or expired"
}
```

---

## 📊 How It Works

### 1. User Login Flow
```
┌──────────────┐
│  User Login  │
│ (username +  │
│  password)   │
└────────┬─────┘
         │
         ↓
┌──────────────────────────────┐
│  1. Verify User Credentials  │
│  2. Hash password comparison  │
└────────┬─────────────────────┘
         │
         ↓
┌──────────────────────────────┐
│  Generate JWT Token          │
│  - Subject: username         │
│  - Claims: role              │
│  - Signed with HS256 key     │
└────────┬─────────────────────┘
         │
         ↓
┌──────────────────────────────┐
│  Store in Redis              │
│  - Key: sso:token:<username> │
│  - TTL: 24 hours (auto-expire)
└────────┬─────────────────────┘
         │
         ↓
┌──────────────────────────────┐
│  Return Token to Client      │
│  (access & refresh tokens)   │
└──────────────────────────────┘
```

### 2. Token Verification Flow (Other Services)
```
┌──────────────────────────┐
│  Other Service           │
│  Receives Client Request │
│  with Bearer Token       │
└────────┬─────────────────┘
         │
         ↓
┌──────────────────────────┐
│  Call /api/auth/verify   │
│  Send token to Auth      │
│  Service                 │
└────────┬─────────────────┘
         │
         ↓
┌──────────────────────────┐
│  1. Validate JWT Signature│
│  2. Check Token in Redis │
│  3. Verify Expiration    │
└────────┬─────────────────┘
         │
         ↓
┌──────────────────────────┐
│  Return User Info        │
│  or 401 Unauthorized     │
└──────────────────────────┘
```

### 3. Redis Storage
```
Key: sso:token:admin
Value: eyJhbGciOiJIUzI1NiJ9.xxx...
TTL: 86400 seconds (24 hours)

Key: sso:user:admin
Value: {
  "id": 1,
  "username": "admin",
  "email": "admin@example.com",
  "role": "ADMIN"
}
TTL: 86400 seconds
```

---

## 🔗 Integration with Other Services

### Java/Spring Boot Integration

```java
@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private RestTemplate restTemplate;

    @PostMapping
    public ResponseEntity<?> createProduct(
            @RequestBody Product product,
            @RequestHeader("Authorization") String authHeader) {
        
        // Verify token with Auth Service
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                "http://auth-service:8080/api/auth/verify",
                entity,
                Map.class
            );

            Boolean isValid = (Boolean) response.getBody().get("valid");
            String username = (String) response.getBody().get("username");

            if (isValid) {
                // Token is valid, process request
                product.setCreatedBy(username);
                return ResponseEntity.ok(productService.save(product));
            } else {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }
}
```

### Node.js/Express Integration

```javascript
const express = require('express');
const axios = require('axios');

app.post('/api/products', async (req, res) => {
    const authHeader = req.headers.authorization;

    try {
        const response = await axios.post(
            'http://auth-service:8080/api/auth/verify',
            {},
            { headers: { Authorization: authHeader } }
        );

        if (response.data.valid) {
            const username = response.data.username;
            // Process request with authenticated user
            res.json({ message: 'Product created', createdBy: username });
        } else {
            res.status(401).json({ error: 'Unauthorized' });
        }
    } catch (error) {
        res.status(401).json({ error: 'Unauthorized' });
    }
});
```

### Python/FastAPI Integration

```python
from fastapi import FastAPI, HTTPException, Header
import httpx

app = FastAPI()

@app.post("/api/products")
async def create_product(product: dict, authorization: str = Header(None)):
    if not authorization:
        raise HTTPException(status_code=401, detail="Missing authorization header")
    
    async with httpx.AsyncClient() as client:
        response = await client.post(
            "http://auth-service:8080/api/auth/verify",
            headers={"Authorization": authorization}
        )
        
        if response.status_code == 200 and response.json()["valid"]:
            username = response.json()["username"]
            # Process request
            return {"message": "Product created", "createdBy": username}
        else:
            raise HTTPException(status_code=401, detail="Unauthorized")
```

---

## 🔐 Environment Variables

Create `.env` file or set system environment variables:

```bash
# Redis Configuration
REDIS_HOST=localhost          # Redis server hostname
REDIS_PORT=6379             # Redis server port
REDIS_PASSWORD=             # Redis password (optional)

# Application Configuration
SERVER_PORT=8080            # Application port

# JWT Configuration
JWT_SECRET=my-super-secret-key-for-jwt-token-generation-minimum-256-bits-required
JWT_EXPIRATION=86400000     # Token expiration in ms (24 hours)
JWT_REFRESH_EXPIRATION=604800000  # Refresh token expiration (7 days)
```

### Update in application.yml
```yaml
spring:
  redis:
    host: ${REDIS_HOST:localhost}
    port: ${REDIS_PORT:6379}
    password: ${REDIS_PASSWORD:}

server:
  port: ${SERVER_PORT:8080}

jwt:
  secret: ${JWT_SECRET:my-super-secret-key-for-jwt-token-generation-minimum-256-bits-required}
  expiration: ${JWT_EXPIRATION:86400000}
  refresh-expiration: ${JWT_REFRESH_EXPIRATION:604800000}
```

---

## 🎮 Service Management

### With Docker
```bash
# Start services
docker-compose up

# Stop services
docker-compose down

# View logs
docker-compose logs -f auth-service

# Restart service
docker-compose restart auth-service
```

### With systemd (Linux)
```bash
# Start
sudo systemctl start sso-auth-service

# Stop
sudo systemctl stop sso-auth-service

# Restart
sudo systemctl restart sso-auth-service

# Status
sudo systemctl status sso-auth-service

# View logs
sudo journalctl -u sso-auth-service -f
```

### With control script
```bash
./sso-control.sh start
./sso-control.sh stop
./sso-control.sh restart
./sso-control.sh status
./sso-control.sh logs
./sso-control.sh logs-follow
```

---

## 🆘 Troubleshooting

### Redis Connection Error
```bash
# Check if Redis is running
redis-cli ping

# If not running, start Redis
redis-server

# Check Redis logs
sudo journalctl -u redis-server
```

### Port Already in Use
```bash
# Find process using port 8080
lsof -i :8080

# Kill the process
kill -9 <PID>

# Or change port in application.yml
server:
  port: 8081
```

### Java/Maven Issues
```bash
# Verify Java version
java -version  # Must be 21+

# Clear Maven cache
mvn clean

# Rebuild
mvn install
```

### Token Validation Fails
```bash
# Check Redis data
redis-cli
> KEYS sso:token:*
> GET sso:token:admin

# Check service logs
docker-compose logs auth-service
```

### Can't Connect to Service
```bash
# Test connectivity
curl -v http://localhost:8080/api/auth/me

# Check if service is running
docker-compose ps
netstat -tulpn | grep 8080
```

---

## 🔒 Security Considerations

### ✅ What This Service Does Well
- ✅ Uses HS256 signing (HMAC-SHA256)
- ✅ Tokens are signed and cannot be tampered with
- ✅ Tokens auto-expire in Redis
- ✅ Passwords are hashed with BCrypt
- ✅ JWT secret is configurable

### ⚠️ Production Recommendations

1. **Use HTTPS/TLS**
```bash
# Enable SSL in application.yml
server:
  ssl:
    key-store: classpath:keystore.jks
    key-store-password: your-password
```

2. **Use Strong JWT Secret**
```bash
# Generate a strong secret (256+ bits)
openssl rand -base64 32
# Output: abc123xyz...
```

3. **Secure Redis**
```yaml
spring:
  redis:
    password: strong-redis-password
    # Or use sentinel/cluster mode
```

4. **Enable CORS Properly**
```java
@CrossOrigin(origins = "https://yourdomain.com")
```

5. **Rate Limiting**
Add rate limiting middleware to prevent brute force attacks.

6. **Audit Logging**
Log all authentication attempts and token usage.

7. **Rotate Secrets Regularly**
Update JWT_SECRET periodically.

8. **Use Environment Secrets**
Never hardcode secrets in code. Use environment variables or secret management systems.

---

## 📝 Default Users

| Username | Password | Role |
|----------|----------|------|
| admin | admin123 | ADMIN |
| user | user123 | USER |

> ⚠️ Change these in production!

---

## 🚀 Next Steps

1. **Replace In-Memory User Storage**
   - Implement JPA with PostgreSQL/MySQL
   - Add user registration endpoint

2. **Add More Features**
   - Two-factor authentication (2FA)
   - OAuth2/Google integration
   - Password reset functionality
   - Account lockout after failed attempts

3. **Improve Monitoring**
   - Add Prometheus metrics
   - Integrate with ELK stack for logging
   - Set up alerts for security events

4. **Scale the Service**
   - Use Redis Cluster for high availability
   - Implement load balancing
   - Add service mesh (Istio, Linkerd)

---

## 📚 Additional Resources

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [Spring Data Redis](https://spring.io/projects/spring-data-redis)
- [JJWT Documentation](https://github.com/jwtk/jjwt)
- [Redis Documentation](https://redis.io/documentation)
- [Docker Documentation](https://docs.docker.com/)

---

## 📄 License

This project is provided as-is for educational and development purposes.

---

## 👨‍💻 Author

Generated for SSO Authentication Service v1.0.0

---

## 🤝 Contributing

Feel free to extend this project:

1. Add new authentication methods
2. Implement database persistence
3. Add more API endpoints
4. Improve documentation
5. Add unit/integration tests

---

**Happy coding! 🎉**
