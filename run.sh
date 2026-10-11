#!/bin/bash
# ================================================================
#  Nexus Store — One-Click Run Script (macOS / Linux)
#  CSE 6234 Software Design | Group_4_TT3L | MMU
# ================================================================
set -e

# Ensure all source files are readable (some environments sometimes end up with weird file perms)
chmod -R a+r src/main/java || true
chmod -R a+r src || true





echo ""
echo "  ╔══════════════════════════════════════╗"
echo "  ║       NEXUS STORE — E-COMMERCE       ║"
echo "  ║  CSE 6234 | Group_4_TT3L | MMU       ║"
echo "  ╚══════════════════════════════════════╝"
echo ""

# ---- Check Java ----
if ! command -v javac &>/dev/null; then
  echo "  [ERROR] javac not found."
  echo "  Please install JDK 11+ from: https://adoptium.net"
  exit 1
fi
JAVA_VER=$(javac -version 2>&1)
echo "  [OK] $JAVA_VER"

# ---- Create output dirs ----
mkdir -p out
echo "  [BUILD] Compiling Java sources..."

# ---- Compile in dependency order ----
CP="out"
if [ -d lib ]; then
  # If lib/*.jar expands to files, include them; otherwise keep classpath as out.
  JARS=$(ls lib/*.jar 2>/dev/null || true)
  if [ -n "$JARS" ]; then
    CP="out:$(echo lib/*.jar | tr ' ' ':')"
  fi
fi


javac -cp "$CP" -d out $(find src/main/java -name "*.java")


echo "  [OK] Compilation successful!"

# ---- Copy web files ----
cp -rf web out/
echo "  [OK] Web files copied."

# ---- Open browser after 1.5s ----
(sleep 1.5 && open "http://localhost:8080" 2>/dev/null \
  || xdg-open "http://localhost:8080" 2>/dev/null \
  || echo "  Open browser: http://localhost:8080") &

# ---- Start server ----
echo ""
echo "  ┌─────────────────────────────────────────┐"
echo "  │  Server: http://localhost:8080          │"
echo "  │  Press Ctrl+C to stop                   │"
echo "  ├─────────────────────────────────────────┤"
echo "  │  john_doe   / password123  (customer)   │"
echo "  │  tech_store / vendor123    (vendor)      │"
echo "  │  admin      / admin123     (admin)       │"
echo "  └─────────────────────────────────────────┘"
echo ""

cd out && java -cp ".:../lib/*" com.ecommerce.controller.EcommerceServer

