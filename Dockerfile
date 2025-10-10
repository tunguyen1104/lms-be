# First stage: Build the application
FROM gradle:8.13-jdk17-alpine AS builder
WORKDIR /app

# Copy everything to the container
COPY . .

# Build the application
RUN gradle build --no-daemon

# Second stage: Run the application
FROM openjdk:17-jdk-alpine

WORKDIR /app

# Copy jar from build stage (fixed stage name)
COPY --from=builder /app/build/libs/*.jar app.jar

# Expose port
EXPOSE 8081

# Run the app
ENTRYPOINT ["java", "-jar", "app.jar"]