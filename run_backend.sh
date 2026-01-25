#!/bin/bash

# be-macro-backend startup script
# Usage: ./run_backend.sh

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

# Run server
echo "[3/3] Starting server on port 5433..."
export DB_PORT=5433
# Using java -jar as it provides more reliable classpath resolution for multi-module projects than spring-boot:run
java -jar be-macro-server/target/be-macro-server-0.0.1-SNAPSHOT.jar
