# ==========================================
# Stage 1: Build the application
# ==========================================
FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /app

# Copy Maven configuration first for dependency caching
COPY pom.xml .

RUN mvn dependency:go-offline -B

# Copy application source
COPY src ./src

# Build executable JAR
RUN mvn clean package -DskipTests


# ==========================================
# Stage 2: Run the application
# ==========================================
FROM eclipse-temurin:17-jre

WORKDIR /app

# Create a non-root application user
RUN groupadd -r spring && useradd -r -g spring spring

# Copy executable JAR
COPY --from=build /app/target/*.jar app.jar

# Set file ownership
RUN chown spring:spring app.jar

# Run as non-root user
USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]