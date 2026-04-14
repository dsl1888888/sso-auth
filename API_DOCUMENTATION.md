# SSO Authentication Service - Spring Boot 3.5 + JDK 21 + Redis

## Overview
SSO (Single Sign-On) authentication service with JWT tokens stored in Redis. Multiple services can share the same login session without needing separate logins.

## Architecture

```
Client Login
    ↓
Auth Service (Spring Boot)
    ↓
Redis (Token Storage)
    ↓
Service 1, Service 2, Service 3 (verify token with Auth Service)
```

## API Endpoints

### 1. Login
**POST** `/api/auth/login`
```json
{
  "username": "admin",
  "password": "admin123"
}
```

**Response:**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "eyJhbGc...",
    "refreshToken": "eyJhbGc...",
    "username": "admin",
    "role": "ADMIN",
    "expiresIn": 86400000,
    "issuedAt": 1234567890
  },
  "timestamp": 1234567890
}
```

### 2. Verify Token (For other services)
**POST** `/api/auth/verify`
```
Headers:
Authorization: Bearer <token>
```

**Response:**
```json
{
  "valid": true,
  "username": "admin",
  "role": "ADMIN",
  "email": "admin@example.com"
}
```

### 3. Get Current User
**GET** `/api/auth/me`
```
Headers:
Authorization: Bearer <token>
```

**Response:**
```json
{
  "id": 1,
  "username": "admin",
  "email": "admin@example.com",
  "role": "ADMIN"
}
```

### 4. Refresh Token
**POST** `/api/auth/refresh`
```
Headers:
Authorization: Bearer <token>
```

**Response:** New AuthToken object

### 5. Logout
**POST** `/api/auth/logout`
```
Headers:
Authorization: Bearer <token>
```

**Response:**
```json
{
  "message": "Logout successful"
}
```

## Default Credentials

| Username | Password | Role |
|----------|----------|------|
| admin | admin123 | ADMIN |
| user | user123 | USER |

## How to Run

### With Docker Compose (Recommended)
```bash
cd sso-auth
docker-compose up --pull always
```

This will start:
- Redis on localhost:6379
- SSO Auth Service on localhost:8080

### Locally (requires Redis running)
```bash
mvn clean install
mvn spring-boot:run
```

## How Other Services Use This Token

### Java/Spring Boot Service
```java
@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private RestTemplate restTemplate;

    @GetMapping
    public ResponseEntity<?> getProducts(@RequestHeader("Authorization") String authHeader) {
        // Verify token with auth service
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        ResponseEntity<Map> response = restTemplate.postForEntity(
            "http://auth-service:8080/api/auth/verify",
            entity,
            Map.class
        );

        if ((Boolean) response.getBody().get("valid")) {
            // Token is valid, serve products
            return ResponseEntity.ok("Products list");
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}
```

### Node.js/Express Service
```javascript
const express = require('express');
const axios = require('axios');

app.get('/api/products', async (req, res) => {
    const authHeader = req.headers.authorization;

    try {
        const response = await axios.post(
            'http://auth-service:8080/api/auth/verify',
            {},
            { headers: { Authorization: authHeader } }
        );

        if (response.data.valid) {
            res.json({ products: [...] });
        } else {
            res.status(401).json({ error: 'Unauthorized' });
        }
    } catch (error) {
        res.status(401).json({ error: 'Unauthorized' });
    }
});
```

## Environment Variables

```
REDIS_HOST=redis          # Redis server hostname
REDIS_PORT=6379          # Redis server port
SERVER_PORT=8080         # Application port
JWT_SECRET=...           # JWT signing secret (min 256 bits)
JWT_EXPIRATION=86400000  # Token expiration (ms) - default 24h
```

## How Redis Token Storage Works

When user logs in:
1. Generate JWT token
2. Store in Redis: `sso:token:<username>` → token value (expires in 24h)
3. Store user session: `sso:user:<username>` → user object
4. Return token to client

When client accesses other services:
1. Send token in Authorization header
2. Other service calls `/api/auth/verify` endpoint
3. Auth service checks Redis for valid token
4. Return user info if valid, 401 if expired/invalid

Token expires from Redis automatically (TTL).

## Security Considerations

- JWT tokens are signed with HS256 algorithm
- Tokens stored in Redis with TTL (auto-expire)
- Passwords hashed with BCrypt
- CORS enabled for all origins (configure in production)
- SSL/TLS should be enabled in production

## Scaling

Since tokens are in Redis (not memory), you can:
- Run multiple auth-service instances
- All point to same Redis
- Session is shared across all instances
- Fully stateless and scalable

## Testing with cURL

### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

### Verify Token
```bash
curl -X POST http://localhost:8080/api/auth/verify \
  -H "Authorization: Bearer <token>"
```

### Get Current User
```bash
curl -X GET http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer <token>"
```

### Logout
```bash
curl -X POST http://localhost:8080/api/auth/logout \
  -H "Authorization: Bearer <token>"
```

## File Structure

```
sso-auth/
├── pom.xml                              # Maven configuration
├── Dockerfile                           # Multi-stage Docker build
├── docker-compose.yml                   # Docker Compose for Redis + App
├── .dockerignore                        # Docker ignore rules
└── src/main/
    ├── java/com/example/
    │   ├── SsoAuthApplication.java      # Main Spring Boot app
    │   ├── controller/
    │   │   └── AuthController.java      # REST endpoints
    │   ├── service/
    │   │   ├── TokenService.java        # Redis token management
    │   │   └── UserService.java         # User management
    │   ├── security/
    │   │   └── JwtTokenProvider.java    # JWT token generation
    │   ├── model/
    │   │   ├── User.java
    │   │   └── AuthToken.java
    │   ├── dto/
    │   │   ├── LoginRequest.java
    │   │   └── LoginResponse.java
    │   └── config/
    │       └── RedisConfig.java         # Redis configuration
    └── resources/
        └── application.yml              # Application config
```

## Next Steps

1. Replace in-memory UserService with database (JPA/Hibernate)
2. Add more endpoints (register, change password, etc.)
3. Configure SSL/TLS for production
4. Add audit logging
5. Implement rate limiting
6. Add 2FA support
