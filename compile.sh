#!/bin/bash
set -e

# Alleen compileren (geen run). Dependencies worden door Maven beheerd.
echo "🔧 Compileren via Maven..."
mvn -q clean compile
echo "✅ Compilatie geslaagd. Uitvoeren met: mvn exec:java  (of ./build.sh)"
