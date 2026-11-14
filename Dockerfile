# Production Dockerfile for StudentShield
FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="StudentShield Engineering Team"
LABEL description="Multi-Signal Opportunity Intelligence System for Fraudulent Internship and Job Detection"

WORKDIR /app

# Copy executable jar
COPY target/studentshield-1.0.0-SNAPSHOT.jar /app/studentshield.jar

# Configure non-root user for security
RUN addgroup -S studentshield && adduser -S studentshield -G studentshield
USER studentshield

EXPOSE 8080

ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/studentshield.jar"]
