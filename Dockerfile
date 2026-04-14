# Stage 1: Builder - Build with Maven
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /app

# Copy pom.xml for dependency caching
COPY pom.xml .

# Download dependencies
RUN mvn dependency:go-offline -B -q

# Copy source code
COPY src ./src

# Build application
RUN mvn clean package -DskipTests -q

# Stage 2: Runtime - Minimal production image
FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

# Copy built JAR from builder
COPY --from=builder /app/target/sso-auth-service-1.0.0.jar app.jar

# Environment variables
ENV REDIS_HOST=redis
ENV REDIS_PORT=6379
ENV SERVER_PORT=8080

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=40s --retries=3 \
    CMD wget --quiet --tries=1 --spider http://localhost:8080/api/auth/me || exit 1

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
