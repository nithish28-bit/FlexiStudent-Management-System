# ============================================================================
# FlexiStudent Management System — Production Dockerfile
# Multi-stage build: Maven → WAR → Tomcat 10.1 (Java 21)
# Deploys under /flexistudent context path
# ============================================================================

# ---- Stage 1: Build the WAR with Maven ----
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /build

# Copy Maven wrapper and POM first for dependency caching
COPY mvnw ./
COPY .mvn .mvn
COPY pom.xml ./

# Make Maven wrapper executable & download dependencies (cached layer)
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Copy source code
COPY src/main ./src/main

# Build the WAR (skip tests — they are run in CI separately)
RUN ./mvnw clean package -DskipTests -B

# ---- Stage 2: Deploy on Tomcat 10.1 ----
FROM tomcat:10.1-jdk21-temurin

# Remove default Tomcat webapps (ROOT, docs, examples, etc.)
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy WAR into webapps with the correct context path name.
# pom.xml <finalName> is "flexistudent", so the WAR is flexistudent.war.
# Deploying as flexistudent.war gives context path /flexistudent.
COPY --from=builder /build/target/flexistudent.war /usr/local/tomcat/webapps/flexistudent.war

# Copy database SQL files so DatabaseInitializer can find them at runtime
COPY database/ /usr/local/tomcat/database/

# Railway injects PORT env var; Tomcat must listen on it
# Default to 8080 if PORT is not set
ENV PORT=8080

# Configure Tomcat to use the PORT variable:
# 1. Enable EnvironmentPropertySource in catalina.properties so server.xml can read OS env vars directly
# 2. Map ${PORT:-8080} into the Connector port in server.xml
# 3. Create setenv.sh to map PORT to Java system property (-DPORT) as dual fallback
RUN echo "org.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource" >> /usr/local/tomcat/conf/catalina.properties && \
    sed -i 's/port="8080"/port="${PORT:-8080}"/' /usr/local/tomcat/conf/server.xml && \
    printf '#!/bin/sh\nexport CATALINA_OPTS="$CATALINA_OPTS -DPORT=${PORT:-8080} -Xms256m -Xmx512m -Djava.security.egd=file:/dev/./urandom"\n' > /usr/local/tomcat/bin/setenv.sh && \
    chmod +x /usr/local/tomcat/bin/setenv.sh

# Expose the default port (documentation only; Railway routes traffic to PORT)
EXPOSE 8080

# Run Tomcat in the foreground (catalina.sh run does NOT daemonize)
CMD ["catalina.sh", "run"]
