#!/bin/bash

echo "=== Server Connectivity Test ==="

# Test 1: Check if port 3000 is open
echo "1. Checking if port 3000 is in use..."
if command -v lsof &> /dev/null; then
    lsof -i :3000
elif command -v netstat &> /dev/null; then
    netstat -an | grep :3000
else
    echo "Cannot check port usage (lsof/netstat not available)"
fi

echo ""

# Test 2: Try to connect to health endpoint
echo "2. Testing HTTP connection to health endpoint..."
if command -v curl &> /dev/null; then
    echo "Using curl:"
    curl -v http://localhost:3000/api/health
elif command -v wget &> /dev/null; then
    echo "Using wget:"
    wget -O- http://localhost:3000/api/health
else
    echo "Neither curl nor wget available for testing"
fi

echo ""

# Test 3: Test login endpoint
echo "3. Testing login endpoint..."
if command -v curl &> /dev/null; then
    echo "Testing POST to /api/login:"
    curl -X POST http://localhost:3000/api/login \
         -H "Content-Type: application/json" \
         -d '{"username":"test","password":"test"}' \
         -v
fi

echo ""
echo "=== End Test ==="