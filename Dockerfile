# =============================================================================
# STAGE 1: Build Stage
# =============================================================================
FROM gradle:8.13-jdk17-alpine AS builder

# Set working directory
WORKDIR /app

# Copy Gradle files first for better layer caching
COPY build.gradle.kts settings.gradle.kts ./
COPY gradle ./gradle

# Download dependencies (cached if build files haven't changed)
RUN gradle dependencies --no-daemon || true

# Copy source code
COPY src ./src

# Build application (skip tests for faster build)
RUN gradle build -x test --no-daemon

# =============================================================================
# STAGE 2: Runtime Stage
# =============================================================================
FROM eclipse-temurin:17-jre-alpine

# Add labels for documentation
LABEL maintainer="tunguyen1104"
LABEL version="1.0.0"
LABEL description="LMS Backend Application"

# Create non-root user for security
RUN addgroup -g 1001 appgroup && \
    adduser -u 1001 -G appgroup -D appuser

# Set working directory
WORKDIR /app

# Create directories for logs and uploads
RUN mkdir -p /var/log/lms /var/lms/uploads && \
    chown -R appuser:appgroup /var/log/lms /var/lms/uploads

# Copy jar from build stage
COPY --from=builder /app/build/libs/*.jar app.jar

# Change ownership of app files
RUN chown -R appuser:appgroup /app

# Switch to non-root user
USER appuser

# Expose application port (DEV uses 8081)
EXPOSE 8081

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8081/actuator/health || exit 1

# JVM options for containerized environment
ENV JAVA_OPTS="-XX:+UseContainerSupport \
    -XX:MaxRAMPercentage=75.0 \
    -XX:InitialRAMPercentage=50.0 \
    -Djava.security.egd=file:/dev/./urandom"

# Run the application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]