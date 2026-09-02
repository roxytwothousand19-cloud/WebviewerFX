#!/bin/bash
set -e

# Web Editor & Viewer - Build & Run
#
# Alle dependencies (JavaFX, RichTextFX, jdk.jsobject) worden door Maven
# beheerd. De applicatie draait via de Launcher-klasse volledig vanaf het
# class-path, zodat de sinds JDK 26 losgekoppelde module 'jdk.jsobject'
# geen module-path-configuratie meer nodig heeft.

echo "🔨 Web Editor & Viewer - Build & Run"
echo "===================================="

if ! command -v mvn &> /dev/null; then
    echo "❌ Maven (mvn) is niet geïnstalleerd"
    exit 1
fi

echo "✅ $(mvn -version 2>&1 | head -n 1)"
echo ""
echo "📝 Compileren..."
mvn -q clean compile

echo "🚀 Applicatie starten..."
mvn -q exec:java
