# --- Stage 1: Build the JAR ---
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

# Copy pom.xml and download dependencies (caches this layer)
COPY scout-scouts/pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build
COPY scout-scouts/src ./src
RUN mvn clean package -DskipTests

# --- Stage 2: Create the Final Image ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Copy the JAR from the build stage
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]