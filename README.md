# NexusStore E-Commerce

An online store with a Java backend, a SQLite database and a plain JavaScript frontend. It uses no web framework.

This was a four-person university project for Software Design at Multimedia University. My part was the payment system with the Strategy pattern.

![Product catalogue](docs/screenshot.png)

## Features

| Role | Can do |
| :--- | :--- |
| Customer | Register, search products, use a cart, pay and follow orders |
| Vendor | Add, edit and delete products, and update the status of orders |
| Admin | See sales and user reports, export them as PDF and change user roles |

Payments, emails and text messages are simulated. The chat window gives prepared answers to common questions.

## Run

You need JDK 11 or newer. The SQLite driver is included.

| System | Command |
| :--- | :--- |
| macOS, Linux | `./run.sh` |
| Windows | `run.bat` |

Then open <http://localhost:8080>. The database `out/nexusstore.db` is created on the first start. Delete it to start again with the sample data.

[`VSCODE_SETUP.md`](VSCODE_SETUP.md) explains how to run the project in VS Code.

### Demo accounts

| Role | Username | Password |
| :--- | :--- | :--- |
| Customer | `john_doe` | `password123` |
| Vendor | `tech_store` | `vendor123` |
| Admin | `admin` | `admin123` |

## Design patterns

**Strategy, for payments** (`pattern/strategy/`). `PaymentProcessor` works with any `PaymentStrategy`: credit card, PayPal or bank transfer. A new payment method needs a new class and one line in `OrderService`.

**Observer, for order updates** (`pattern/observer/`). When the status of an `Order` changes, it notifies the email, text message and inventory observers. The inventory observer reduces the stock when an order is confirmed.

**Factory Method, for products** (`pattern/factory/`). `ProductFactoryRegistry` picks the factory that creates an electronics, clothing or digital product.

## Structure

```
src/main/java/com/ecommerce/
├── controller/   HTTP server and API routes
├── service/      Login, products and orders
├── pattern/      Strategy, Observer and Factory
├── repository/   Interfaces, and their SQLite versions in dao/
├── database/     Connection, tables and sample data
└── model/        Users, products, carts and orders
web/              Frontend
tests/            API checks
```

## API

| Method | Path | Who | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/products` | Everyone | List, or filter with `?search=` or `?category=` |
| `GET` | `/api/products/{id}` | Everyone | One product |
| `POST` | `/api/auth/register` | Everyone | Create a customer account |
| `POST` | `/api/auth/login` | Everyone | Log in and get a token |
| `GET` | `/api/cart` | Customer | Show the cart |
| `POST` | `/api/cart/add`, `update`, `remove`, `clear` | Customer | Change the cart |
| `POST` | `/api/checkout` | Customer | Pay and place the order |
| `GET` | `/api/orders` | Logged in | Own orders, or all orders for vendors and admins |
| `POST` | `/api/orders/status` | Vendor, admin | Move an order to the next status |
| `GET` | `/api/vendor/products` | Vendor | Own products |
| `POST` | `/api/vendor/products/add`, `update`, `stock`, `delete` | Vendor | Change own products |
| `GET` | `/api/admin/report`, `/api/admin/users` | Admin | Totals and users |
| `POST` | `/api/admin/users/role` | Admin | Change a user's role |

Send the token as `Authorization: Bearer <token>`.

## Test

```bash
./test.sh
```

This starts the server with a temporary database and checks the API for each role. It needs Python 3, and port 8080 must be free.

## Known limits

- Passwords are stored as plain text, because this is a demo. Do not use a real password.
- Logins and carts are kept in memory, so they are lost when the server stops.
- Product images that a vendor uploads, and the Lock button for users, only change the open page.
- The pages also open without the server. They then use built-in demo data.
