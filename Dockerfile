
# Stage 1: Build the application
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy Maven wrapper and project configuration
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Ensure Maven wrapper is executable
RUN chmod +x mvnw

# Copy application source code
COPY src/ src/

# Build the Spring Boot executable JAR
RUN ./mvnw --batch-mode -DskipTests package


# Stage 2: Run the application
FROM eclipse-temurin:21-jre

WORKDIR /app

# Create a non-root user
RUN groupadd --system spring \
    && useradd --system --gid spring --create-home spring

# Copy the packaged application
COPY --from=build /app/target/identity-service-0.0.1-SNAPSHOT.jar /app/app.jar

# Run as a non-root user
USER spring

# Identity Service port
EXPOSE 8081

# Start the application
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
