# 🚀 Nexus Store — VS Code Setup Guide
### CSE 6234 Software Design | Group_4_TT3L | MMU

---

## ✅ Step 1 — Install Required Software

### 1A. Install JDK 21 (Java Development Kit)
> ⚠️ You need JDK (not just JRE). JDK includes `javac` (the compiler).

1. Go to **https://adoptium.net**
2. Download **Temurin 21 LTS** for your OS (Windows / macOS / Linux)
3. Run the installer — check **"Set JAVA_HOME"** and **"Add to PATH"** during install
4. Verify in terminal:
   ```
   java -version
   javac -version
   ```
   Both should show version 21.x

---

### 1B. Install VS Code
1. Go to **https://code.visualstudio.com**
2. Download and install for your OS

---

### 1C. Install VS Code Extensions
Open VS Code → press `Ctrl+Shift+X` (Extensions panel) → search and install:

| Extension | Publisher | Purpose |
|-----------|-----------|---------|
| **Extension Pack for Java** | Microsoft | Java language support + debugger |
| **Language Support for Java** | Red Hat | Code completion, syntax |
| **Live Server** | Ritwick Dey | Optional: preview HTML files |

> 💡 When you open the project, VS Code will show a pop-up: **"Do you want to install recommended extensions?"** — click **Install All**.

---

## ✅ Step 2 — Open the Project in VS Code

1. Open VS Code
2. Click **File → Open Folder**
3. Navigate to and select the **`ecommerce`** folder
4. VS Code will detect it as a Java project automatically

You should see the file tree:
```
ecommerce/
├── .vscode/          ← VS Code config (already set up for you)
├── src/              ← Java source code
├── web/              ← HTML + CSS + JavaScript frontend
├── run.sh            ← macOS/Linux one-click runner
├── run.bat           ← Windows one-click runner
└── README.md
```

---

## ✅ Step 3 — Run the Java Server

### Option A: Using Terminal (Recommended — works 100%)

**Windows:**
1. Press `Ctrl+\`` to open the integrated terminal
2. Type:
   ```
   run.bat
   ```
3. Wait for: `Server started on port 8080`

**macOS / Linux:**
1. Press `Ctrl+\`` to open the integrated terminal
2. Type:
   ```
   chmod +x run.sh
   ./run.sh
   ```
3. Wait for: `Server started on port 8080`

---

### Option B: Using VS Code Tasks (Ctrl+Shift+B)

1. Press `Ctrl+Shift+B` → select **"3. Run Server"**
2. VS Code will compile and run automatically
3. Terminal shows the server output

---

### Option C: Using VS Code Debugger (F5)

1. Press `F5` or click **Run → Start Debugging**
2. Select **"▶ Run Nexus Store Server"**
3. Server starts in debug mode (you can set breakpoints!)

---

## ✅ Step 4 — Open the Website

Once you see this in the terminal:
```
==============================================
  Ecommerce Server started on port 8080
  Open: http://localhost:8080
==============================================
```

Open your browser and go to: **http://localhost:8080**

---

## ✅ Step 5 — Demo Accounts

| Role | Username | Password | What They Can Do |
|------|----------|----------|-----------------|
| 👤 Customer | `john_doe` | `password123` | Browse, add to cart, checkout, view orders |
| 🏪 Vendor | `tech_store` | `vendor123` | Manage products, update stock, fulfill orders |
| 👑 Admin | `admin` | `admin123` | View reports, manage users, change roles, export PDF |

---

## ✅ Step 6 — Test All Fixed Features

### Fix 1 + 6: Fulfill Orders (Vendor — Use Case 9)
1. Log in as **Vendor** (`tech_store`)
2. Click **"Fulfill Orders"** in the top navigation
3. You will see all orders with action buttons:
   - `✓ Confirm` — moves order from PENDING → CONFIRMED
   - `🚚 Mark Shipped` — moves CONFIRMED → SHIPPED
   - `✓ Mark Delivered` — moves SHIPPED → DELIVERED
   - `✕ Cancel` — cancels the order
4. Each update shows an **Observer Pattern banner** confirming Email + SMS sent

### Fix 2: Payment Validation
1. Log in as **Customer** → add items to cart → checkout
2. Try clicking **"Place Order & Pay"** with empty fields → system blocks it
3. Enter invalid card (e.g. only 3 digits) → shows specific error message
4. Enter expired expiry date → shows "card has expired" message
5. Fill valid details → order processes successfully

### Fix 3: Product Image Upload
1. Log in as **Vendor** → Dashboard → **"+ Add Product"**
2. Click the image upload area → select a JPG/PNG from your computer
3. Preview appears below the upload area
4. Product is saved with the image displayed on the product card

### Fix 4: Edit Product Stock
1. Log in as **Vendor** → Dashboard
2. In the products table, click the **"Edit"** button next to stock number
3. A modal opens: enter new stock quantity → click **"Save Stock"**
4. Stock updates instantly in the table

### Fix 5: Stock on Product Creation
1. Log in as **Vendor** → **"+ Add Product"**
2. Fill in: Name, Category, Price, and **Initial Stock Quantity** (new field)
3. Product is created with the specified stock

### Fix 7: Generate Reports + PDF Export (Admin — Use Case 10)
1. Log in as **Admin** → Dashboard
2. Select report type from the dropdown: Sales / User Audit / Inventory / Full
3. Click **"📊 Generate"** → report renders on screen
4. Click **"⬇ Export PDF"** → PDF downloads to your computer

### Fix 8: Role Management (Admin — Use Case 12)
1. Log in as **Admin** → Dashboard
2. In the Users table, find a user row
3. Use the **role dropdown** to select a new role
4. Click **"✓ Save Role"** → badge updates immediately
5. Try to change your own role or remove the last admin → blocked with error message

---

## ⚠️ Troubleshooting

### "javac not found" on Windows
- Check that you installed JDK (not JRE)
- Open System Properties → Environment Variables
- Add `C:\Program Files\Eclipse Adoptium\jdk-21\bin` to **PATH**
- Restart terminal

### "Port 8080 already in use"
```bash
# Windows
netstat -ano | findstr :8080
taskkill /PID <pid> /F

# macOS/Linux
lsof -ti:8080 | xargs kill -9
```

### "Cannot find symbol" compilation error
- Make sure you are running from the **`ecommerce`** folder, not inside `src`
- Check that all `.java` files are present in `src/main/java/`

### Website shows blank page
- Check that `web/` folder is inside `out/` (the run script does this automatically)
- Hard refresh browser: `Ctrl+Shift+R`

### Demo Mode (no Java server)
The website fully works in **Demo Mode** without the Java server:
- Open `NexusStore_Preview.html` directly in your browser
- All UI features work using in-memory JavaScript state
- Login with demo accounts works offline

---

## 🗂️ Project File Map

```
Design Pattern     Java Files                           Purpose
─────────────────────────────────────────────────────────────────
Strategy Pattern   pattern/strategy/PaymentStrategy.java    Interface
                   pattern/strategy/CreditCardPayment.java  Concrete
                   pattern/strategy/PayPalPayment.java      Concrete
                   pattern/strategy/BankTransferPayment.java Concrete
                   pattern/strategy/PaymentProcessor.java   Context

Observer Pattern   pattern/observer/OrderObserver.java      Interface
                   pattern/observer/EmailNotification.java  Concrete
                   pattern/observer/SMSNotification.java    Concrete
                   pattern/observer/InventoryManager.java   Concrete
                   model/Order.java                         Subject

Factory Pattern    pattern/factory/ProductFactory.java      Abstract
                   pattern/factory/ElectronicsFactory.java  Concrete
                   pattern/factory/ClothingFactory.java     Concrete
                   pattern/factory/DigitalFactory.java      Concrete
                   pattern/factory/ProductFactoryRegistry.java Registry
```

---

*CSE 6234 Software Design Assignment | Group_4_TT3L | Multimedia University*
