#!/bin/bash
# Veritabanını sıfırlar: Postgres volume silinir, container yeniden başlar.
# Kullanım: ./scripts/reset-db.sh (be-macro-backend dizininden)
set -e
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$BACKEND_DIR"
echo "Stopping containers and removing Postgres volume..."
docker compose down -v
echo "Starting Postgres and RabbitMQ..."
docker compose up -d postgres rabbitmq
echo "Waiting for Postgres to be ready..."
sleep 5
until docker compose exec -T postgres pg_isready -U postgres 2>/dev/null; do
  sleep 1
done
echo "DB reset complete. Next: run Spring Boot (Flyway will run migrations from scratch)."
