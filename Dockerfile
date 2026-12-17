# Build and run the Spring Boot API (used by Render.com, works on any Docker host).
# Settings come from environment variables: DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET, CORS_ORIGINS.

# 1) build the jar
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# 2) run it on a small Java image
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Render tells the app which port to use in $PORT (default 8080 when run locally)
ENV PORT=8080
EXPOSE 8080
# Memory settings sized for Render's free plan (512 MB RAM, 0.1 CPU)
CMD ["sh", "-c", "java -Xmx280m -Xss512k -XX:MaxMetaspaceSize=140m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -jar app.jar --server.port=${PORT}"]
