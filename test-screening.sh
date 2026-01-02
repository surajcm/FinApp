#!/bin/bash
# Quick test script to run screening and see diagnostics

echo "Running stock screening test..."
echo ""

# Compile if needed
mvn -q compile

# Run with option 1 (Screen Stocks) automatically
echo "1" | mvn -q exec:java -Dexec.mainClass="com.swingtrading.Main" 2>&1 | grep -A 50 "STOCK SCREENING"
