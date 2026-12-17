#!/usr/bin/env bash
# Compiles the project and runs the API checks against a temporary database.
# Needs Python 3, and port 8080 must be free.
set -euo pipefail
cd "$(dirname "$0")"
root="$PWD"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

mkdir "$work/out"
javac -encoding UTF-8 -d "$work/out" -cp "lib/*" $(find src/main/java -name "*.java")
cp -r src web "$work/"
cp -r web "$work/out/"
cd "$work/out"
python3 "$root/tests/api_test.py" java -cp ".:$root/lib/*" com.ecommerce.controller.EcommerceServer
