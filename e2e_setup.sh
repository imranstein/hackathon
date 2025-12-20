#!/bin/bash

# Exit on error
set -e

echo "=== Starting E2E Environment ==="

# 1. Start Backend Services
echo "Starting Backend Services (Docker)..."
cd "/Users/imranabdul/Documents/GitHub/Kifiya/hackathon /infra"
docker compose up -d --build decisioning-api model-service
cd ..

echo "Waiting for services to initialize..."
sleep 10

# 2. Start Dashboard (Instructions)
echo "For Dashboard, run:"
echo "cd apps/dashboard && npm run dev"

echo "=== Environment Setup Complete ==="
echo "Run 'python3 e2e_backend_check.py' to verify backend."
