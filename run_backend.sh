#!/bin/bash

# be-macro-backend startup script
# Önce: Docker Compose ile Postgres + RabbitMQ ayağa kaldırın (docker compose up -d)
# Sonra: ./run_backend.sh veya IDE'den Spring Boot Run

set -e

echo "=============================================="
echo "  BeMacro Backend Startup Script"
echo "=============================================="

# Check for Java 21
if ! java -version 2>&1 | grep -q "21"; then
    echo "WARNING: Java 21 is recommended. Current version:"
    java -version
fi

# Clean local repository for datasource module to prevent stale cached artifacts
echo "[1/3] Cleaning local artifacts..."
rm -rf ~/.m2/repository/com/bemacro/be-macro-datasource

# Full clean build
echo "[2/3] Building project (skipping tests)..."
mvn clean install -DskipTests

# Run server (DB: localhost:5433, Server: http://localhost:8080)
echo "[3/3] Starting Spring Boot server (port 8080, DB 5433)..."
export DB_HOST=${DB_HOST:-localhost}
export DB_PORT=${DB_PORT:-5433}
export DB_NAME=${DB_NAME:-bemacro}
# Using java -jar for reliable classpath
java -jar be-macro-server/target/be-macro-server-0.0.1-SNAPSHOT.jar
