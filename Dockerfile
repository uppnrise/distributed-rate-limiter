# Multi-stage Docker build for Distributed Rate Limiter
# Build stage
FROM eclipse-temurin:21.0.13_9-jdk AS build

# Set working directory
WORKDIR /app

# Copy the entire project
COPY . .

# Make mvnw executable and build the application
RUN chmod +x mvnw && ./mvnw package -DskipTests -B

# Runtime stage: prebuilt patched Java 21 base, published by runtime-image.yml.
FROM ghcr.io/uppnrise/distributed-rate-limiter:runtime-c43ac37e3a2b255141912ac29cde40f0b2002b0b@sha256:83ca64477246b6c1cd804a5c39a6cc06643b82a36be38b1f40d9c5e4414f83fe AS runtime

# Set working directory
WORKDIR /app

# Copy the built JAR with its final ownership, avoiding an extra writable layer.
COPY --from=build --chown=appuser:appuser /app/target/*.jar app.jar

# Switch to non-root user
USER appuser

# Expose port
EXPOSE 8080

# Configure JVM options for containerized environment
ENV JAVA_OPTS="-Djava.security.egd=file:/dev/./urandom -Xmx512m -Xms256m"

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
    CMD wget -q --spider http://localhost:8080/actuator/health || exit 1

# Start the application with graceful shutdown
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
