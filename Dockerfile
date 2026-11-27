# ==============================================================================
# VayuKavach AI — Multi-Stage Production Dockerfile (512 MB Free-Tier Optimized)
# Builds React/Vite frontend + Java 21 Spring Boot unified single-service JAR
# ==============================================================================

# Stage 1: Build React + TypeScript Frontend
FROM node:22-alpine AS frontend-builder
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
ARG VITE_API_BASE_URL=
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}
RUN npm run build

# Stage 2: Build Spring Boot 3.4 Backend with bundled frontend static assets
FROM maven:3.9-eclipse-temurin-21-alpine AS backend-builder
WORKDIR /app/backend

# Use Google's high-quota Maven Central CDN mirror to avoid repo.maven.apache.org 429 on shared cloud builders
RUN mkdir -p /root/.m2 && printf '<settings>\n  <mirrors>\n    <mirror>\n      <id>google-maven-central</id>\n      <name>GCS Maven Central Mirror</name>\n      <url>https://maven-central.storage-download.googleapis.com/maven2</url>\n      <mirrorOf>central</mirrorOf>\n    </mirror>\n  </mirrors>\n</settings>\n' > /root/.m2/settings.xml

COPY backend/pom.xml ./
COPY backend/src ./src
# Bundle compiled React dist/ into Spring Boot static resources
COPY --from=frontend-builder /app/frontend/dist ./src/main/resources/static
RUN mvn clean package -DskipTests -B -Dmaven.wagon.http.retryHandler.count=5

# Stage 3: Minimal 512MB-friendly Java 21 JRE Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Create non-root user for security
RUN addgroup -S vayu && adduser -S vayu -G vayu
COPY --from=backend-builder /app/backend/target/*.jar app.jar
RUN chown vayu:vayu app.jar
USER vayu

# Tuned for 512 MB total container RAM (leaves room for Metaspace, Tomcat, & OS overhead)
ENV JAVA_TOOL_OPTIONS="-XX:+UseSerialGC -XX:InitialRAMPercentage=25.0 -XX:MaxRAMPercentage=55.0 -XX:MaxMetaspaceSize=128m -Xss512k -XX:+TieredCompilation -XX:TieredStopAtLevel=1 -Djava.security.egd=file:/dev/./urandom"
ENV SPRING_PROFILES_ACTIVE=prod
ENV PORT=8080

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- http://localhost:${PORT}/api/v1/health || exit 1

ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT} -jar /app/app.jar"]
