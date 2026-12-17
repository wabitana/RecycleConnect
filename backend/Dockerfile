# Stage 1: Build WAR using Maven and JDK 21
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

# Stage 2: Deploy WAR to Apache Tomcat 10.1
FROM tomcat:10.1-jdk21-temurin

# Remove default Tomcat apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy built WAR as ROOT.war so endpoints are served at /api/*
COPY --from=builder /build/target/recycleconnect.war /usr/local/tomcat/webapps/ROOT.war

# Create controlled upload directory outside webroot
RUN mkdir -p /app/uploads/materials /app/uploads/company-docs

ENV UPLOAD_DIRECTORY=/app/uploads \
    APP_ENV=development \
    SESSION_COOKIE_SECURE=false \
    FRONTEND_ORIGIN=http://localhost:5173

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=20s --retries=5 \
  CMD curl -fsS http://localhost:8080/api/health || exit 1

CMD ["catalina.sh", "run"]
