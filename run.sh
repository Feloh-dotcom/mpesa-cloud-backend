#!/bin/bash

# =====================================================
# M-Pesa Backend Build and Run Script
# =====================================================

echo "========================================"
echo "M-Pesa Backend - Build & Run"
echo "========================================"
echo ""

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Check if Maven is installed
if ! command -v mvn &> /dev/null; then
    echo -e "${RED}Maven not found. Please install Maven first.${NC}"
    exit 1
fi

echo -e "${YELLOW}1. Building project...${NC}"
mvn clean package

if [ $? -ne 0 ]; then
    echo -e "${RED}Build failed!${NC}"
    exit 1
fi

echo -e "${GREEN}✓ Build successful!${NC}"
echo ""

# Check if JAR was created
JAR_FILE="target/mpesa-cloud-backend-1.0.0.jar"
if [ ! -f "$JAR_FILE" ]; then
    echo -e "${RED}JAR file not found at $JAR_FILE${NC}"
    exit 1
fi

echo -e "${YELLOW}2. Starting backend...${NC}"
echo ""

# Run the JAR
java -jar "$JAR_FILE"

# Trap Ctrl+C
trap 'echo "Shutting down..."; exit 0' SIGINT SIGTERM
