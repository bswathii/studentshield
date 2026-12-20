# Multi-stage Production Dockerfile for StudentShield (Render / Cloud ready)
FROM maven:3.9.6-eclipse-temurin-17-alpine AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests -q

FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="StudentShield Engineering Team"
LABEL description="Multi-Signal Opportunity Intelligence System for Fraudulent Internship and Job Detection"

WORKDIR /app

# Copy built executable jar from build stage
COPY --from=build /build/target/studentshield-1.0.0-SNAPSHOT.jar /app/studentshield.jar

# Configure non-root user for security
RUN addgroup -S studentshield && \
    adduser -S studentshield -G studentshield && \
    mkdir -p /app/data && \
    chown -R studentshield:studentshield /app

USER studentshield

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -Djava.security.egd=file:/dev/./urandom -Dserver.port=${PORT:-8080} -jar /app/studentshield.jar"]
