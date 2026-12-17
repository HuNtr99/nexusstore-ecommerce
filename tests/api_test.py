"""API checks for NexusStore. Run with ./test.sh (it uses a temporary database)."""
import json
import signal
import subprocess
import sys
import time
import urllib.error
import urllib.request

ROOT = "http://localhost:8080"


def call(method, path, body=None, token=None):
    req = urllib.request.Request(ROOT + path, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    data = json.dumps(body).encode() if body is not None else None
    try:
        with urllib.request.urlopen(req, data, timeout=5) as res:
            return res.status, res.read().decode()
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode()


def api(method, path, body=None, token=None):
    status, text = call(method, "/api" + path, body, token)
    return status, json.loads(text)


def login(username, password):
    return api("POST", "/auth/login", {"username": username, "password": password})[1].get("token")


def stock(product_id):
    return api("GET", "/products/" + product_id)[1]["stock"]


def check(name, passed):
    print(("PASS  " if passed else "FAIL  ") + name)
    if not passed:
        raise SystemExit(1)


def run():
    john = login("john_doe", "password123")
    vendor = login("tech_store", "vendor123")
    rival = login("fashion_hub", "vendor123")
    admin = login("admin", "admin123")
    check("demo accounts can log in", all([john, vendor, rival, admin]))
    check("wrong password is refused", login("admin", "wrong") is None)

    # Checkout
    api("POST", "/cart/add", {"productId": "PROD001", "quantity": "2"}, john)
    status, order = api("POST", "/checkout", {
        "paymentMethod": "creditcard", "paymentDetail1": "4000000000001234,12/30,123"}, john)
    check("checkout works", status == 200 and order["success"])
    check("stock is reduced and saved", stock("PROD001") == 48)
    orders = api("GET", "/orders", token=john)[1]
    check("customer sees the order", [o["orderId"] for o in orders] == [order["orderId"]])
    check("order keeps its items", orders[0]["itemCount"] == 1 and orders[0]["status"] == "CONFIRMED")
    status, _ = api("POST", "/cart/add", {"productId": "PROD001", "quantity": "49"}, john)
    check("cannot add more than the stock", status == 400)

    # New customer
    new = {"username": "new_user", "email": "new@example.com", "password": "secret1",
           "address": "1 Jalan Test, Cyberjaya"}
    check("customer can register", api("POST", "/auth/register", new)[0] == 200)
    newbie = login("new_user", "secret1")
    api("POST", "/cart/add", {"productId": "PROD003", "quantity": "1"}, newbie)
    status, _ = api("POST", "/checkout", {"paymentMethod": "paypal", "paymentDetail1": "new@example.com"}, newbie)
    check("new customer can order", status == 200)
    orders = api("GET", "/orders", token=newbie)[1]
    check("address with a comma is kept", orders[0]["shippingAddress"] == new["address"])

    # Order status
    step = {"orderId": order["orderId"], "status": "SHIPPED"}
    check("customer cannot change a status", api("POST", "/orders/status", step, john)[0] == 403)
    check("vendor can ship an order", api("POST", "/orders/status", step, vendor)[0] == 200)
    back = {"orderId": order["orderId"], "status": "CONFIRMED"}
    check("order cannot go backwards", api("POST", "/orders/status", back, vendor)[0] == 400)
    check("stock is reduced only once", stock("PROD001") == 48)

    # Vendor products
    check("vendor sees own products", len(api("GET", "/vendor/products", token=vendor)[1]) == 6)
    item = {"name": "USB, \"Type C\" Cable", "category": "electronics", "price": "9.5",
            "stock": "7", "description": "1 m"}
    status, made = api("POST", "/vendor/products/add", item, vendor)
    saved = api("GET", "/products/" + made["productId"])[1]
    check("vendor can add a product", status == 200 and saved["name"] == item["name"] and saved["stock"] == 7)
    edit = {"productId": made["productId"], "stock": "3"}
    check("vendor cannot edit another vendor's product",
          api("POST", "/vendor/products/stock", edit, rival)[0] == 404)
    api("POST", "/vendor/products/stock", edit, vendor)
    check("vendor can change stock", stock(made["productId"]) == 3)
    api("POST", "/vendor/products/delete", edit, vendor)
    check("vendor can delete a product", api("GET", "/products/" + made["productId"])[0] == 404)
    sold = {"productId": "PROD001"}
    check("product with orders cannot be deleted",
          api("POST", "/vendor/products/delete", sold, vendor)[0] == 400)
    item["price"] = "abc"
    check("invalid price is refused", api("POST", "/vendor/products/add", item, vendor)[0] == 400)

    # Admin
    report = api("GET", "/admin/report", token=admin)[1]
    check("report counts real orders", report["totalOrders"] == 2 and report["totalRevenue"] == 4249.97)
    check("admin sees all users", len(api("GET", "/admin/users", token=admin)[1]) == 5)
    role = {"username": "new_user", "role": "vendor"}
    check("only admins can change roles", api("POST", "/admin/users/role", role, vendor)[0] == 403)
    check("admin can change a role", api("POST", "/admin/users/role", role, admin)[0] == 200)
    promoted = login("new_user", "secret1")
    check("new role works", api("GET", "/vendor/products", token=promoted)[0] == 200)

    # Static files
    check("home page is served", "<html" in call("GET", "/")[1].lower())
    import socket
    with socket.create_connection(("localhost", 8080)) as s:
        s.sendall(b"GET /../nexusstore.db HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n")
        reply = b""
        while chunk := s.recv(4096):
            reply += chunk
    check("database file is not served", b"SQLite format" not in reply)


server = subprocess.Popen(sys.argv[1:], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
try:
    for _ in range(50):
        time.sleep(0.2)
        try:
            urllib.request.urlopen(ROOT, timeout=1)
            break
        except OSError:
            if server.poll() is not None:
                raise SystemExit("Server did not start. Is port 8080 in use?")
    run()
finally:
    server.send_signal(signal.SIGTERM)
    server.wait()
