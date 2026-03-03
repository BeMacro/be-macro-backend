#!/bin/bash

# be-macro-backend - Local Environment Reset Script
# This script stops Docker containers, removes volumes (clears local DB/RabbitMQ),
# cleans the Maven build, and restarts the containers.

echo "=========================================="
echo " Starting Backend Reset (be-macro-backend)"
echo "=========================================="

echo "[1/4] Stopping Docker containers and removing volumes..."
# -v flag ensures that volumes (e.g., postgres_data, rabbitmq_data) are removed
docker-compose down -v

echo "[2/4] Cleaning Maven Build..."
# Runs mvn clean to remove the target directories
mvn clean

echo "[3/4] Starting Docker containers in background..."
docker-compose up -d

echo "[4/4] Waiting for services to initialize..."
sleep 5

echo "=========================================="
echo " Backend Reset Completed Successfully!    "
echo "=========================================="
echo ""
echo "You can now run the application:"
echo "1. via IDE (IntelliJ, Eclipse, etc.)"
echo "2. or using Maven: mvn spring-boot:run"

