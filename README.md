# SpendVue AI Server

Spring Boot backend for the SpendVue Android application, providing secure Google OAuth authentication and JWT-based session management.

## Overview

The SpendVue AI Server acts as an authentication proxy between the Android app and Google's OAuth 2.0 service. It validates Google ID tokens, creates user records, and issues signed JWTs for secure local-first architecture where all financial data remains on the Android device.

## Architecture

- **Local-First Design**: Financial data (accounts, transactions) stays on Android device
- **Authentication Proxy**: Only user authentication records (`users` table) are stored server-side
- **Stateless JWT**: HS256-signed tokens with 30-day expiration
- **Multi-Client Support**: Accepts both Android and web client IDs for token validation
- **H2 Database**: In-memory storage (ready for PostgreSQL migration)

## Features

- ✅ Google OAuth 2.0 ID token validation
- ✅ JWT generation and verification (HS256)
- ✅ User creation/management with Google `sub` claim
- ✅ CORS configured for Android emulator (`10.0.2.2:8080`)
- ✅ H2 in-memory database with console
- ✅ Dummy authentication endpoint for development
- ✅ Comprehensive error handling with HTTP status codes
- ✅ Spring Security with permit-all for auth endpoints

## Tech Stack

- **Java 17** with Spring Boot 3.2.3
- **Spring Security** for authentication/authorization
- **Spring Data JPA** with H2 database
- **jjwt 0.12.5** for JWT operations
- **Google API Client** for token verification
- **Spring WebFlux** for HTTP client operations
- **H2 Database** (in-memory, production-ready for PostgreSQL)

## Getting Started

### Prerequisites

- Java 17 or higher
- Apache Maven 3.9+
- Google OAuth credentials (Firebase/Google Cloud Console)

### Installation

1. Clone the repository:
   ```bash
   git clone <repository-url>
   cd SpendVue-AI-Server
   ```

2. Configure environment variables:
   ```bash
   # Optional: Set JWT secret (default provided in application.yml)
   export JWT_SECRET="your-256-bit-secret-base64-encoded"
   ```

3. Build and run:
   ```bash
   mvn clean compile
   mvn spring-boot:run
   ```

   Or use the batch script (Windows):
   ```bash
   run.bat
   ```

4. Server starts at `http://localhost:8080`

## Configuration

### Application Properties (`src/main/resources/application.yml`)

```yaml
server:
  port: 8080

spring:
  application:
    name: SpendVue-AI-Server
  datasource:
    url: jdbc:h2:mem:spendvue;DB_CLOSE_ON_EXIT=FALSE
  jpa:
    hibernate:
      ddl-auto: update
  h2:
    console:
      enabled: true
      path: /h2-console

app:
  jwt:
    secret: ${JWT_SECRET:BPSd9y5gvX99ug+yKeAjBKpAx4GucOeB9W88XNOL3OI=}
    expiration-ms: 2592000000  # 30 days
  google:
    client-ids: "android-client-id,web-client-id"
```

### Google OAuth Setup

1. **Firebase Console**:
   - Create Android app with package `com.spendvue`
   - Download `google-services.json`
   - Note Android client ID

2. **Google Cloud Console**:
   - Configure OAuth consent screen (External user type)
   - Add test users
   - Create OAuth 2.0 credentials (web client ID)

3. **Update Configuration**:
   - Add both Android and web client IDs to `app.google.client-ids`
   - Ensure Android app uses web client ID for CredentialManager

## API Endpoints

### Authentication

| Method | Endpoint | Description | Request Body |
|--------|----------|-------------|--------------|
| `POST` | `/auth/google` | Real Google OAuth authentication | `{"idToken": "google-id-token"}` |
| `POST` | `/auth/google/dummy` | Dummy authentication for development | `{"displayName": "Test", "email": "test@example.com"}` |
| `GET` | `/auth/health` | Service health check | - |

### Database Console

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/h2-console` | H2 database web console |
| `GET` | `/actuator/health` | Spring Boot Actuator health |

### Example Requests

**Dummy Authentication:**
```bash
curl -X POST http://localhost:8080/auth/google/dummy \
  -H "Content-Type: application/json" \
  -d '{"displayName":"Test User","email":"test@example.com"}'
```

**Response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "user_id": "1",
  "email": "test@example.com",
  "name": "Test User"
}
```

## Database Schema

### Users Table
```sql
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    google_sub VARCHAR(255) UNIQUE NOT NULL,
    email VARCHAR(255) NOT NULL,
    name VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    last_login TIMESTAMP
);
```

- `google_sub`: Google's unique user identifier ("sub" claim)
- `email`: User's email from Google profile
- `name`: User's display name from Google profile
- `created_at`: Account creation timestamp
- `last_login`: Last authentication timestamp

## Development

### Project Structure
```
src/main/java/com/spendvue/
├── config/           # Spring Security & CORS configuration
├── controller/       # REST endpoints (AuthController)
├── dto/             # Data transfer objects
├── entity/          # JPA entities (User)
├── repository/      # Data repositories (UserRepository)
└── service/         # Business logic (AuthService, JwtService, GoogleTokenVerifier)
```

### Building and Testing

1. **Compile**:
   ```bash
   mvn clean compile
   ```

2. **Run Tests**:
   ```bash
   mvn test
   ```

3. **Package**:
   ```bash
   mvn clean package
   ```

4. **Run with Maven**:
   ```bash
   mvn spring-boot:run
   ```

### H2 Database Console

When the server is running:
1. Navigate to `http://localhost:8080/h2-console`
2. JDBC URL: `jdbc:h2:mem:spendvue`
3. Username: `sa`
4. Password: (leave empty)

## Integration with Android App

### Android Configuration
```kotlin
// app/build.gradle.kts
buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8080/\"")
buildConfigField("String", "WEB_CLIENT_ID", "\"your-web-client-id\"")
```

### Authentication Flow
1. Android app uses CredentialManager to get Google ID token
2. Sends token to `POST /auth/google`
3. Backend validates token, creates/updates user
4. Returns JWT with `user_id` claim
5. Android stores JWT, extracts `user_id` for local Room database scoping

### Network Security
Android `network_security_config.xml` allows cleartext HTTP to `10.0.2.2` for development.

## Error Handling

### Error Response Format
```json
{
  "error_code": "INVALID_TOKEN",
  "message": "Google token expired"
}
```

### Common Error Codes
| Code | HTTP Status | Description |
|------|-------------|-------------|
| `MISSING_TOKEN` | 400 | ID token is required |
| `INVALID_TOKEN` | 401 | Invalid Google token |
| `TOKEN_EXPIRED` | 401 | Google token expired |
| `UNAUTHORIZED_CLIENT` | 401 | Unauthorized client |
| `USER_CREATION_FAILED` | 500 | Failed to create user |
| `INTERNAL_ERROR` | 500 | Internal server error |

## Deployment

### Production Considerations

1. **Database Migration**:
   - Replace H2 with PostgreSQL
   - Update `application.yml` datasource configuration

2. **Security**:
   - Enable HTTPS with valid certificate
   - Restrict CORS to production domains
   - Use environment variables for secrets

3. **Monitoring**:
   - Add Spring Boot Actuator endpoints
   - Implement logging and metrics

### Environment Variables
```bash
# Required for production
export JWT_SECRET="base64-encoded-256-bit-secret"
export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/spendvue"
export SPRING_DATASOURCE_USERNAME="postgres"
export SPRING_DATASOURCE_PASSWORD="secure-password"
```

## Contributing

1. Fork the repository
2. Create a feature branch
3. Commit changes with descriptive messages
4. Push to the branch
5. Create a Pull Request

## License

This project is proprietary software. All rights reserved.

## Support

For issues and questions:
- Check the [Android repository](https://github.com/your-org/SpendVue-Android)
- Review Firebase/Google Cloud Console configuration
- Enable debug logging: `logging.level.com.spendvue=DEBUG`

---

**SpendVue AI Server** - Secure authentication backend for local-first financial tracking