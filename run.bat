@echo off
REM ================================================================
REM  Nexus Store — One-Click Run Script (Windows)
REM  CSE 6234 Software Design, Multimedia University
REM ================================================================

echo.
chcp 65001 >nul
echo   ╔══════════════════════════════════════╗
echo   ║       NEXUS STORE — E-COMMERCE       ║
echo   ║  CSE 6234 Software Design            ║
echo   ╚══════════════════════════════════════╝
echo.

REM ---- Check Java ----
javac -version >nul 2>&1
if %errorlevel% neq 0 (
    echo   [ERROR] javac not found.
    echo   Install JDK 11+ from: https://adoptium.net
    echo   Make sure JAVA_HOME is set and JDK/bin is in PATH.
    pause & exit /b 1
)
echo   [OK] Java compiler found.

REM ---- Create output dir ----
if not exist out mkdir out
echo   [BUILD] Compiling Java sources...

javac -encoding UTF-8 -d out -sourcepath src\main\java src\main\java\com\ecommerce\controller\EcommerceServer.java
if %errorlevel% neq 0 (
    echo   [ERROR] Compilation failed. See errors above.
    pause & exit /b 1
)
echo   [OK] Compilation successful!

REM ---- Copy web files ----
if exist out\web rmdir /s /q out\web
xcopy /e /i /q web out\web >nul
echo   [OK] Web files copied.

REM ---- Open browser ----
timeout /t 2 /nobreak >nul
start "" "http://localhost:8080"

REM ---- Run server ----
echo.
echo   ┌─────────────────────────────────────────┐
echo   │  Server: http://localhost:8080          │
echo   │  Press Ctrl+C to stop                   │
echo   ├─────────────────────────────────────────┤
echo   │  john_doe   / password123  (customer)   │
echo   │  tech_store / vendor123    (vendor)      │
echo   │  admin      / admin123     (admin)       │
echo   └─────────────────────────────────────────┘
echo.

cd out

REM ---- Build runtime classpath (include local sqlite-jdbc jar) ----
set "RUNTIME_CP=.;..\lib\*"
java -cp "%RUNTIME_CP%" com.ecommerce.controller.EcommerceServer
pause
