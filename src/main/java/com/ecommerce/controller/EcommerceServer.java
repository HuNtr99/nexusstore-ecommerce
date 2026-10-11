package com.ecommerce.controller;

import com.ecommerce.model.*;
import com.ecommerce.service.*;
import com.ecommerce.repository.DataStore;
import com.ecommerce.database.DatabaseInitializer;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * EcommerceServer - Main HTTP Server
 *
 * Serves the HTML frontend and handles REST API calls from JavaScript.
 * All business logic is delegated to Service classes (SRP).
 *
 * Endpoints:
 *   GET  /                  -> serves index.html
 *   GET  /api/products      -> list all products
 *   GET  /api/products/{id} -> single product
 *   POST /api/auth/login    -> login
 *   POST /api/auth/register -> register
 *   GET  /api/cart          -> get cart (session-based)
 *   POST /api/cart/add      -> add to cart
 *   POST /api/cart/remove   -> remove from cart
 *   POST /api/checkout      -> full checkout flow
 *   GET  /api/orders        -> get orders for user
 *   POST /api/orders/status -> update order status (vendor/admin)
 *   GET  /api/admin/users   -> admin: list all users
 *   GET  /api/admin/report  -> admin: generate report
 */
public class EcommerceServer {

    private static AuthService authService = new AuthService();
    private static ProductService productService = new ProductService();
    private static OrderService orderService = new OrderService();
    private static DataStore dataStore = DataStore.getInstance();

    // Simple session store: sessionToken -> username
    private static Map<String, String> sessions = new HashMap<>();

    public static void main(String[] args) throws Exception {
        // Initialize database on startup
        System.out.println("==============================================");
        System.out.println("  Initializing NexusStore Database...");
        System.out.println("==============================================");
        DatabaseInitializer.initialize();

        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Static file serving
        server.createContext("/", new StaticFileHandler());

        // API routes
        server.createContext("/api/products", EcommerceServer::handleProducts);
        server.createContext("/api/auth/login", EcommerceServer::handleLogin);
        server.createContext("/api/auth/register", EcommerceServer::handleRegister);
        server.createContext("/api/cart", EcommerceServer::handleCart);
        server.createContext("/api/checkout", EcommerceServer::handleCheckout);
        server.createContext("/api/orders", EcommerceServer::handleOrders);
        server.createContext("/api/admin", EcommerceServer::handleAdmin);
        server.createContext("/api/vendor", EcommerceServer::handleVendor);

        server.setExecutor(null);
        server.start();
        System.out.println("==============================================");
        System.out.println("  Ecommerce Server started on port " + port);
        System.out.println("  Open: http://localhost:" + port);
        System.out.println("==============================================");
        System.out.println("  Demo Accounts:");
        System.out.println("  Customer : john_doe / password123");
        System.out.println("  Vendor   : tech_store / vendor123");
        System.out.println("  Admin    : admin / admin123");
        System.out.println("==============================================");
    }

    // ---- PRODUCT HANDLER ----
    static void handleProducts(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equals(exchange.getRequestMethod())) { sendResponse(exchange, 200, "{}"); return; }

        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getQuery();

        List<Product> products;
        if (query != null && query.startsWith("search=")) {
            String keyword = query.substring(7);
            products = productService.searchProducts(decodeURL(keyword));
        } else if (query != null && query.startsWith("category=")) {
            String cat = query.substring(9);
            products = productService.getProductsByCategory(decodeURL(cat));
        } else {
            products = productService.getAllProducts();
        }

        // Check if requesting a single product by ID
        String[] pathParts = path.split("/");
        if (pathParts.length >= 4) {
            String productId = pathParts[3];
            Product p = productService.getProductById(productId);
            if (p != null) {
                sendResponse(exchange, 200, productToJson(p));
            } else {
                sendResponse(exchange, 404, "{\"error\":\"Product not found\"}");
            }
            return;
        }

        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < products.size(); i++) {
            json.append(productToJson(products.get(i)));
            if (i < products.size() - 1) json.append(",");
        }
        json.append("]");
        sendResponse(exchange, 200, json.toString());
    }

    // ---- AUTH HANDLERS ----
    static void handleLogin(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equals(exchange.getRequestMethod())) { sendResponse(exchange, 200, "{}"); return; }
        if (!"POST".equals(exchange.getRequestMethod())) { sendResponse(exchange, 405, "{}"); return; }

        Map<String, String> body = parseBody(exchange);
        String username = body.getOrDefault("username", "");
        String password = body.getOrDefault("password", "");

        User user = authService.login(username, password);
        if (user != null) {
            String token = "TOKEN-" + UUID.randomUUID().toString();
            sessions.put(token, username);
            String json = "{\"success\":true,\"token\":\"" + token + "\","
                    + "\"username\":\"" + user.getUsername() + "\","
                    + "\"role\":\"" + user.getUserType() + "\","
                    + "\"email\":\"" + user.getEmail() + "\"}";
            sendResponse(exchange, 200, json);
        } else {
            sendResponse(exchange, 401, "{\"success\":false,\"message\":\"Invalid username or password.\"}");
        }
    }

    static void handleRegister(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equals(exchange.getRequestMethod())) { sendResponse(exchange, 200, "{}"); return; }
        if (!"POST".equals(exchange.getRequestMethod())) { sendResponse(exchange, 405, "{}"); return; }

        Map<String, String> body = parseBody(exchange);
        String username = body.getOrDefault("username", "");
        String email    = body.getOrDefault("email", "");
        String password = body.getOrDefault("password", "");
        String address  = body.getOrDefault("address", "");

        boolean success = authService.register(username, email, password, address);
        if (success) {
            sendResponse(exchange, 200, "{\"success\":true,\"message\":\"Registration successful!\"}");
        } else {
            sendResponse(exchange, 400, "{\"success\":false,\"message\":\"Username already taken.\"}");
        }
    }

    // ---- CART HANDLER ----
    static void handleCart(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equals(exchange.getRequestMethod())) { sendResponse(exchange, 200, "{}"); return; }

        Customer customer = getCustomerFromSession(exchange);
        if (customer == null) { sendResponse(exchange, 401, "{\"error\":\"Not authenticated\"}"); return; }

        String method = exchange.getRequestMethod();

        if ("GET".equals(method)) {
            sendResponse(exchange, 200, cartToJson(customer.getCart()));
            return;
        }

        if ("POST".equals(method)) {
            Map<String, String> body = parseBody(exchange);
            String path = exchange.getRequestURI().getPath();

            if (path.contains("/add")) {
                String productId = body.getOrDefault("productId", "");
                int qty = Integer.parseInt(body.getOrDefault("quantity", "1"));
                Product product = productService.getProductById(productId);
                if (product != null) {
                    customer.addToCart(product, qty);
                    sendResponse(exchange, 200, "{\"success\":true,\"message\":\"Added to cart.\"}");
                } else {
                    sendResponse(exchange, 404, "{\"error\":\"Product not found\"}");
                }
            } else if (path.contains("/remove")) {
                String productId = body.getOrDefault("productId", "");
                customer.getCart().removeItem(productId);
                sendResponse(exchange, 200, "{\"success\":true}");
            } else if (path.contains("/update")) {
                String productId = body.getOrDefault("productId", "");
                int qty = Integer.parseInt(body.getOrDefault("quantity", "1"));
                customer.getCart().updateQuantity(productId, qty);
                sendResponse(exchange, 200, "{\"success\":true}");
            } else if (path.contains("/clear")) {
                customer.getCart().clear();
                sendResponse(exchange, 200, "{\"success\":true}");
            } else {
                sendResponse(exchange, 400, "{\"error\":\"Unknown cart action\"}");
            }
        }
    }

    // ---- CHECKOUT HANDLER ----
    static void handleCheckout(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equals(exchange.getRequestMethod())) { sendResponse(exchange, 200, "{}"); return; }
        if (!"POST".equals(exchange.getRequestMethod())) { sendResponse(exchange, 405, "{}"); return; }

        Customer customer = getCustomerFromSession(exchange);
        if (customer == null) { sendResponse(exchange, 401, "{\"error\":\"Not authenticated\"}"); return; }

        Map<String, String> body = parseBody(exchange);
        String paymentMethod  = body.getOrDefault("paymentMethod", "creditcard");
        String paymentDetail1 = body.getOrDefault("paymentDetail1", "4000000000001234,12/25,123");
        String paymentDetail2 = body.getOrDefault("paymentDetail2", "");

        OrderService.CheckoutResult result = orderService.checkout(customer, paymentMethod, paymentDetail1, paymentDetail2);

        if (result.success) {
            String json = "{\"success\":true,\"message\":\"" + escapeJson(result.message) + "\","
                    + "\"orderId\":\"" + result.order.getOrderId() + "\","
                    + "\"total\":" + result.order.getTotalAmount() + "}";
            sendResponse(exchange, 200, json);
        } else {
            sendResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(result.message) + "\"}");
        }
    }

    // ---- ORDERS HANDLER ----
    static void handleOrders(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equals(exchange.getRequestMethod())) { sendResponse(exchange, 200, "{}"); return; }

        String token = getToken(exchange);
        String username = sessions.get(token);
        if (username == null) { sendResponse(exchange, 401, "{\"error\":\"Not authenticated\"}"); return; }

        User user = dataStore.findByUsername(username);
        String path = exchange.getRequestURI().getPath();

        if ("POST".equals(exchange.getRequestMethod()) && path.contains("/status")) {
            // Vendor or Admin updating order status
            Map<String, String> body = parseBody(exchange);
            String orderId = body.getOrDefault("orderId", "");
            String status  = body.getOrDefault("status", "");
            try {
                OrderStatus newStatus = OrderStatus.valueOf(status.toUpperCase());
                orderService.updateOrderStatus(orderId, newStatus);
                sendResponse(exchange, 200, "{\"success\":true}");
            } catch (Exception e) {
                sendResponse(exchange, 400, "{\"error\":\"Invalid status\"}");
            }
            return;
        }

        // GET orders
        Collection<Order> allOrders = dataStore.getAllOrders();
        List<Order> filtered = new ArrayList<>();

        if ("customer".equals(user.getUserType())) {
            Customer c = (Customer) user;
            filtered = dataStore.getOrdersByCustomer(c.getCustomerId());
        } else {
            filtered = new ArrayList<>(allOrders);
        }

        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < filtered.size(); i++) {
            json.append(orderToJson(filtered.get(i)));
            if (i < filtered.size() - 1) json.append(",");
        }
        json.append("]");
        sendResponse(exchange, 200, json.toString());
    }

    // ---- ADMIN HANDLER ----
    static void handleAdmin(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equals(exchange.getRequestMethod())) { sendResponse(exchange, 200, "{}"); return; }

        User user = getUserFromSession(exchange);
        if (user == null || !"admin".equals(user.getUserType())) {
            sendResponse(exchange, 403, "{\"error\":\"Admin access required\"}"); return;
        }

        String path = exchange.getRequestURI().getPath();

        if (path.contains("/users")) {
            Collection<User> users = dataStore.getAllUsers();
            StringBuilder json = new StringBuilder("[");
            List<User> userList = new ArrayList<>(users);
            for (int i = 0; i < userList.size(); i++) {
                User u = userList.get(i);
                json.append("{\"username\":\"").append(u.getUsername())
                    .append("\",\"email\":\"").append(u.getEmail())
                    .append("\",\"role\":\"").append(u.getUserType()).append("\"}");
                if (i < userList.size() - 1) json.append(",");
            }
            json.append("]");
            sendResponse(exchange, 200, json.toString());
        } else if (path.contains("/report")) {
            Collection<Order> orders = dataStore.getAllOrders();
            double revenue = orders.stream().mapToDouble(Order::getTotalAmount).sum();
            String json = "{\"totalOrders\":" + orders.size()
                    + ",\"totalRevenue\":" + String.format("%.2f", revenue)
                    + ",\"totalProducts\":" + dataStore.getAllProducts().size()
                    + ",\"totalUsers\":" + dataStore.getAllUsers().size() + "}";
            sendResponse(exchange, 200, json);
        }
    }

    // ---- VENDOR HANDLER ----
    static void handleVendor(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equals(exchange.getRequestMethod())) { sendResponse(exchange, 200, "{}"); return; }

        User user = getUserFromSession(exchange);
        if (user == null || !"vendor".equals(user.getUserType())) {
            sendResponse(exchange, 403, "{\"error\":\"Vendor access required\"}"); return;
        }

        Vendor vendor = (Vendor) user;
        String path = exchange.getRequestURI().getPath();

        if ("GET".equals(exchange.getRequestMethod()) && path.contains("/products")) {
            List<Product> vendorProducts = productService.getProductsByVendor(vendor.getUserId());
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < vendorProducts.size(); i++) {
                json.append(productToJson(vendorProducts.get(i)));
                if (i < vendorProducts.size() - 1) json.append(",");
            }
            json.append("]");
            sendResponse(exchange, 200, json.toString());
        } else if ("POST".equals(exchange.getRequestMethod()) && path.contains("/products/add")) {
            Map<String, String> body = parseBody(exchange);
            String name     = body.getOrDefault("name", "");
            String category = body.getOrDefault("category", "electronics");
            double price    = Double.parseDouble(body.getOrDefault("price", "0"));
            Product product = productService.addProduct(category, name, price, vendor.getUserId());
            vendor.addProduct(product);
            sendResponse(exchange, 200, "{\"success\":true,\"productId\":\"" + product.getProductId() + "\"}");
        } else if ("POST".equals(exchange.getRequestMethod()) && path.contains("/products/delete")) {
            Map<String, String> body = parseBody(exchange);
            String productId = body.getOrDefault("productId", "");
            productService.deleteProduct(productId);
            sendResponse(exchange, 200, "{\"success\":true}");
        }
    }

    // ---- HELPERS ----

    static Customer getCustomerFromSession(HttpExchange exchange) {
        String token = getToken(exchange);
        String username = sessions.get(token);
        if (username == null) return null;
        User user = dataStore.findByUsername(username);
        return (user instanceof Customer) ? (Customer) user : null;
    }

    static User getUserFromSession(HttpExchange exchange) {
        String token = getToken(exchange);
        String username = sessions.get(token);
        return username != null ? dataStore.findByUsername(username) : null;
    }

    static String getToken(HttpExchange exchange) {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return "";
    }

    static Map<String, String> parseBody(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes());
        Map<String, String> map = new HashMap<>();
        if (body.isEmpty()) return map;
        // Simple JSON parser for flat objects
        body = body.trim().replaceAll("[{}\"]", "");
        for (String pair : body.split(",")) {
            String[] kv = pair.trim().split(":", 2);
            if (kv.length == 2) {
                map.put(kv[0].trim(), kv[1].trim());
            }
        }
        return map;
    }

    static void sendResponse(HttpExchange exchange, int code, String body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        byte[] bytes = body.getBytes("UTF-8");
        exchange.sendResponseHeaders(code, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.getResponseBody().close();
    }

    static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    static String decodeURL(String s) {
        try { return java.net.URLDecoder.decode(s, "UTF-8"); }
        catch (Exception e) { return s; }
    }

    static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    // ---- JSON Serializers ----

    static String productToJson(Product p) {
        return "{\"productId\":\"" + p.getProductId() + "\","
                + "\"name\":\"" + escapeJson(p.getName()) + "\","
                + "\"description\":\"" + escapeJson(p.getDescription()) + "\","
                + "\"price\":" + p.getPrice() + ","
                + "\"stock\":" + p.getStock() + ","
                + "\"category\":\"" + p.getCategory() + "\","
                + "\"vendorId\":\"" + p.getVendorId() + "\","
                + "\"imageUrl\":\"" + escapeJson(p.getImageUrl()) + "\"}";
    }

    static String cartToJson(Cart cart) {
        StringBuilder sb = new StringBuilder("{\"cartId\":\"" + cart.getCartId() + "\","
                + "\"totalAmount\":" + cart.calculateTotal() + ","
                + "\"items\":[");
        List<CartItem> items = cart.getItems();
        for (int i = 0; i < items.size(); i++) {
            CartItem item = items.get(i);
            sb.append("{\"productId\":\"").append(item.getProduct().getProductId()).append("\",")
              .append("\"name\":\"").append(escapeJson(item.getProduct().getName())).append("\",")
              .append("\"price\":").append(item.getProduct().getPrice()).append(",")
              .append("\"quantity\":").append(item.getQuantity()).append(",")
              .append("\"subtotal\":").append(item.calculateSubtotal()).append("}");
            if (i < items.size() - 1) sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }

    static String orderToJson(Order o) {
        return "{\"orderId\":\"" + o.getOrderId() + "\","
                + "\"status\":\"" + o.getStatus() + "\","
                + "\"totalAmount\":" + o.getTotalAmount() + ","
                + "\"orderDate\":\"" + o.getOrderDate().toString() + "\","
                + "\"shippingAddress\":\"" + escapeJson(o.getShippingAddress()) + "\","
                + "\"customerEmail\":\"" + o.getCustomerEmail() + "\","
                + "\"itemCount\":" + o.getItems().size() + "}";
    }

    // ---- Static File Handler ----
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            String uriPath = exchange.getRequestURI().getPath();
            if (uriPath.equals("/")) uriPath = "/index.html";

            String webRoot = "web";
            File file = new File(webRoot + uriPath);

            if (!file.exists()) {
                // Try serving index.html for SPA routing
                file = new File(webRoot + "/index.html");
            }

            if (file.exists()) {
                String contentType = getContentType(uriPath);
                exchange.getResponseHeaders().set("Content-Type", contentType);
                byte[] bytes = Files.readAllBytes(file.toPath());
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
            } else {
                String msg = "404 Not Found";
                exchange.sendResponseHeaders(404, msg.length());
                exchange.getResponseBody().write(msg.getBytes());
            }
            exchange.getResponseBody().close();
        }

        String getContentType(String path) {
            if (path.endsWith(".html")) return "text/html";
            if (path.endsWith(".css"))  return "text/css";
            if (path.endsWith(".js"))   return "application/javascript";
            if (path.endsWith(".png"))  return "image/png";
            if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
            if (path.endsWith(".svg"))  return "image/svg+xml";
            return "text/plain";
        }
    }
}
