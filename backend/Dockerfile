# Stage 1: Build the Spring Boot application
FROM maven:3.9-eclipse-temurin-25 AS builder

WORKDIR /app

# Copy parent and backend POMs first to leverage Docker layer caching
COPY pom.xml .
COPY backend/pom.xml ./backend/

# Download dependencies offline
RUN mvn -pl backend -am dependency:go-offline -B

# Copy backend source code and package the application
COPY backend/src ./backend/src
RUN mvn -pl backend -am clean package -DskipTests -B

# Stage 2: Lightweight runtime image
FROM eclipse-temurin:25-jre

WORKDIR /app

# Copy only the executable JAR from the builder stage
COPY --from=builder /app/backend/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]