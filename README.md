# Nexus Store — E-Commerce System
### CSE 6234 Software Design | Group_4_TT3L | MMU TERM 2610

---

## 👥 Group Members

| Name | Student ID |
|------|-----------|
| MUHAMMAD FUAD BIN MOHTAR | 243UC245XA |
| RAMADAN SULAIMAN ABDLRAZAQ | 243UC246B7 |
| ABDULLAH MOHAMED AHMED | 242UC2441D |
| MD BELAL HOSSAIN | 243UC24644 |

---

## 🏗️ Architecture Overview

```
ecommerce/
├── src/main/java/com/ecommerce/
│   ├── model/                    ← Domain classes (User, Product, Order, Cart...)
│   │   ├── User.java             ← Abstract base class (LSP)
│   │   ├── Customer.java         ← extends User
│   │   ├── Vendor.java           ← extends User
│   │   ├── Admin.java            ← extends User
│   │   ├── Product.java          ← Base product class
│   │   ├── ElectronicsProduct.java
│   │   ├── ClothingProduct.java
│   │   ├── DigitalProduct.java
│   │   ├── Cart.java / CartItem.java
│   │   ├── Order.java            ← Subject in Observer Pattern
│   │   ├── OrderItem.java
│   │   ├── OrderStatus.java      ← Enum: PENDING→CONFIRMED→SHIPPED→DELIVERED
│   │   └── Report.java
│   │
│   ├── pattern/
│   │   ├── strategy/             ← Design Pattern 1: Strategy
│   │   │   ├── PaymentStrategy.java      (interface)
│   │   │   ├── CreditCardPayment.java    (concrete)
│   │   │   ├── PayPalPayment.java        (concrete)
│   │   │   ├── BankTransferPayment.java  (concrete)
│   │   │   └── PaymentProcessor.java     (context)
│   │   │
│   │   ├── observer/             ← Design Pattern 2: Observer
│   │   │   ├── OrderObserver.java        (interface)
│   │   │   ├── EmailNotification.java    (concrete observer)
│   │   │   ├── SMSNotification.java      (concrete observer)
│   │   │   └── InventoryManager.java     (concrete observer)
│   │   │
│   │   └── factory/              ← Design Pattern 3: Factory Method
│   │       ├── ProductFactory.java       (abstract)
│   │       ├── ElectronicsFactory.java   (concrete)
│   │       ├── ClothingFactory.java      (concrete)
│   │       ├── DigitalFactory.java       (concrete)
│   │       └── ProductFactoryRegistry.java
│   │
│   ├── service/                  ← Business Logic Layer (SRP, DIP)
│   │   ├── AuthService.java      ← Login/Register only
│   │   ├── ProductService.java   ← Product catalog operations
│   │   └── OrderService.java     ← Checkout: wires Strategy + Observer
│   │
│   ├── repository/               ← Data access layer (DIP)
│   │   └── DataStore.java        ← In-memory store + pre-loaded sample data
│   │
│   └── controller/               ← HTTP Server (REST API)
│       └── EcommerceServer.java  ← Built-in com.sun.net.httpserver
│
└── web/                          ← Frontend (HTML + CSS + JavaScript)
    ├── index.html                ← Apple-inspired dark UI, single page app
    └── js/
        └── app.js                ← All client logic + AI chatbot
```

---

## 🎨 Design Patterns Implemented

### 1. Strategy Pattern — Payment Processing
**Location:** `pattern/strategy/`

The `PaymentProcessor` (Context) holds a `PaymentStrategy` (interface).  
At runtime, the user selects a payment method and the correct strategy is injected.

```
PaymentProcessor → PaymentStrategy ← CreditCardPayment
                                   ← PayPalPayment
                                   ← BankTransferPayment
```

**OCP + DIP:** Adding Bitcoin payment = create `BitcoinPayment implements PaymentStrategy`. Zero changes to `PaymentProcessor`.

---

### 2. Observer Pattern — Order Notifications
**Location:** `pattern/observer/`, `model/Order.java`

`Order` (Subject) maintains a list of `OrderObserver`.  
When `order.updateStatus(CONFIRMED)` is called → `notifyObservers()` fires automatically.

```
Order.updateStatus() → notifyObservers() → EmailNotification.update()
                                         → SMSNotification.update()
                                         → InventoryManager.update()
```

**Low Coupling + Scalability:** Add `PushNotification` observer without touching `Order`.

---

### 3. Factory Method Pattern — Product Creation
**Location:** `pattern/factory/`

The `Vendor` does not call `new ElectronicsProduct()` directly. Instead it uses `ProductFactoryRegistry.createProduct("electronics", name, price, vendorId)` which selects the right factory.

```
ProductFactoryRegistry → ElectronicsFactory → ElectronicsProduct (with warranty)
                       → ClothingFactory    → ClothingProduct (with size)
                       → DigitalFactory     → DigitalProduct (with downloadUrl)
```

**OCP + SRP:** Adding `FurnitureProduct` = create `FurnitureFactory` + `FurnitureProduct`. Zero changes elsewhere.

---

## 🔐 SOLID Principles Applied

| Principle | Where Applied |
|-----------|--------------|
| **SRP** — Single Responsibility | `Order` only manages data; `EmailNotification` only sends email; `AuthService` only handles login |
| **OCP** — Open/Closed | `PaymentStrategy` & `ProductFactory` — extend via new classes, never modify existing |
| **LSP** — Liskov Substitution | `Customer`, `Vendor`, `Admin` all substitute `User`; all `PaymentStrategy` impls are interchangeable |
| **ISP** — Interface Segregation | `OrderObserver` has one method only; role interfaces (`ICustomerActions`, `IVendorActions`) are separate |
| **DIP** — Dependency Inversion | `PaymentProcessor` depends on `PaymentStrategy` interface; `OrderService` wires impls at runtime |

---

## 🚀 How to Run

### Requirements
- **Java JDK 11+** (JDK 21 recommended)
- A modern web browser

### Steps

**macOS / Linux:**
```bash
cd ecommerce
chmod +x run.sh
./run.sh
```

**Windows:**
```
cd ecommerce
run.bat
```

**Manual (any OS):**
```bash
# 1. Compile
mkdir -p out
find src -name "*.java" > sources.txt
javac -d out -sourcepath src/main/java @sources.txt

# 2. Copy web files
cp -r web out/

# 3. Run
cd out
java -cp . com.ecommerce.controller.EcommerceServer
```

Then open: **http://localhost:8080**

---

## 🔑 Demo Accounts

| Role | Username | Password | Capabilities |
|------|----------|----------|-------------|
| Customer | `john_doe` | `password123` | Browse, cart, checkout, order history |
| Vendor | `tech_store` | `vendor123` | Manage products, view listings |
| Admin | `admin` | `admin123` | View all users, system reports |

---

## 🛒 System Features

### Customer Flow (follows Use Case Diagram)
1. Register / Login
2. Browse & Search Products (search bar + category filter)
3. View Product Details (quick view modal)
4. Manage Shopping Cart (add, remove, update quantity)
5. View Order Summary
6. Place Order & Pay (Strategy Pattern — Credit Card / PayPal / Bank Transfer)
7. Track Order Status (Observer Pattern — auto notifications)

### Vendor Flow
1. Login → redirected to Vendor Dashboard
2. View My Product Listings
3. Add New Product (Factory Pattern — select category → factory creates correct type)
4. Delete Products
5. Fulfill Orders (update order status)

### Admin Flow
1. Login → redirected to Admin Dashboard
2. View System Reports (total orders, revenue, users, products)
3. Manage User Accounts (view all users with roles)
4. Generate Reports

---

## 🤖 AI Chatbot
The integrated AI assistant uses the **Anthropic Claude API**.  
It is restricted to store-related questions only:
- Products & pricing
- Orders & tracking
- Cart & checkout
- Payment methods
- Delivery & returns
- Account & roles

Unrelated questions are politely declined.

---

## 📊 Database (ERD Implementation)

The system uses an in-memory data store (`DataStore.java` — Singleton pattern) that mirrors the ERD from the documentation:

| Entity | Java Class |
|--------|-----------|
| `users` | `User`, `Customer`, `Vendor`, `Admin` |
| `products` | `Product`, `ElectronicsProduct`, `ClothingProduct`, `DigitalProduct` |
| `carts` | `Cart` |
| `cart_items` | `CartItem` |
| `orders` | `Order` |
| `order_items` | `OrderItem` |
| `payments` | `PaymentProcessor` + Strategy classes |
| `categories` | Product `category` field |

---

## 📝 References

1. Gamma, E., Helm, R., Johnson, R., & Vlissides, J. (1994). *Design Patterns: Elements of Reusable Object-Oriented Software.* Addison-Wesley.
2. Bass, L., Clements, P., & Kazman, R. (2012). *Software Architecture in Practice* (3rd ed.). Addison-Wesley.
3. Martin, R. C. (2017). *Clean Architecture: A Craftsman's Guide to Software Structure and Design.* Prentice Hall.
