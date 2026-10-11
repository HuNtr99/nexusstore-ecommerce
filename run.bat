@echo off
REM ================================================================
REM  Nexus Store — One-Click Run Script (Windows)
REM  CSE 6234 Software Design | Group_4_TT3L | MMU
REM ================================================================

echo.
echo   ╔══════════════════════════════════════╗
echo   ║       NEXUS STORE — E-COMMERCE       ║
echo   ║  CSE 6234 ^| Group_4_TT3L ^| MMU       ║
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

REM ---- Write source list ----
(
echo src\main\java\com\ecommerce\model\OrderStatus.java
echo src\main\java\com\ecommerce\model\Report.java
echo src\main\java\com\ecommerce\model\Product.java
echo src\main\java\com\ecommerce\model\ElectronicsProduct.java
echo src\main\java\com\ecommerce\model\ClothingProduct.java
echo src\main\java\com\ecommerce\model\DigitalProduct.java
echo src\main\java\com\ecommerce\model\CartItem.java
echo src\main\java\com\ecommerce\model\Cart.java
echo src\main\java\com\ecommerce\model\User.java
echo src\main\java\com\ecommerce\pattern\observer\OrderObserver.java
echo src\main\java\com\ecommerce\pattern\observer\EmailNotification.java
echo src\main\java\com\ecommerce\pattern\observer\SMSNotification.java
echo src\main\java\com\ecommerce\pattern\observer\InventoryManager.java
echo src\main\java\com\ecommerce\model\Order.java
echo src\main\java\com\ecommerce\model\OrderItem.java
echo src\main\java\com\ecommerce\model\Customer.java
echo src\main\java\com\ecommerce\model\Vendor.java
echo src\main\java\com\ecommerce\model\Admin.java
echo src\main\java\com\ecommerce\pattern\strategy\PaymentStrategy.java
echo src\main\java\com\ecommerce\pattern\strategy\CreditCardPayment.java
echo src\main\java\com\ecommerce\pattern\strategy\PayPalPayment.java
echo src\main\java\com\ecommerce\pattern\strategy\BankTransferPayment.java
echo src\main\java\com\ecommerce\pattern\strategy\PaymentProcessor.java
echo src\main\java\com\ecommerce\pattern\factory\ProductFactory.java
echo src\main\java\com\ecommerce\pattern\factory\ElectronicsFactory.java
echo src\main\java\com\ecommerce\pattern\factory\ClothingFactory.java
echo src\main\java\com\ecommerce\pattern\factory\DigitalFactory.java
echo src\main\java\com\ecommerce\pattern\factory\ProductFactoryRegistry.java
echo src\main\java\com\ecommerce\repository\DataStore.java
echo src\main\java\com\ecommerce\service\AuthService.java
echo src\main\java\com\ecommerce\service\ProductService.java
echo src\main\java\com\ecommerce\service\OrderService.java
echo src\main\java\com\ecommerce\controller\EcommerceServer.java
) > sources.txt

javac -d out -sourcepath src\main\java @sources.txt
if %errorlevel% neq 0 (
    echo   [ERROR] Compilation failed. See errors above.
    del sources.txt
    pause & exit /b 1
)
del sources.txt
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
set "RUNTIME_CP=.:../lib/*"
java -cp "%RUNTIME_CP%" com.ecommerce.controller.EcommerceServer
pause
