# Build stage
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Copy the entire project
COPY . .

# Build the fat JAR for the backend
RUN ./gradlew :backend:shadowJar --no-daemon

# Run stage
FROM eclipse-temurin:21-jre
WORKDIR /app

# Copy the JAR from the build stage
COPY --from=build /app/backend/build/libs/backend-0.0.1-all.jar app.jar

# Expose the port (Ktor default 8080)
EXPOSE 8080

# Run the app
ENTRYPOINT ["java", "-jar", "app.jar"]
