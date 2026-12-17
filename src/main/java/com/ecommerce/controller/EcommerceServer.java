package com.ecommerce.controller;

import com.ecommerce.model.*;
import com.ecommerce.service.*;
import com.ecommerce.database.DatabaseInitializer;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
 *   POST /api/admin/users/role -> admin: change a user's role
 *   GET  /api/admin/report  -> admin: generate report
 *   GET  /api/vendor/products -> vendor: own products
 *   POST /api/vendor/products/{add|update|stock|delete}
 */
public class EcommerceServer {

    private static AuthService authService = new AuthService();
    private static ProductService productService = new ProductService();
    private static OrderService orderService = new OrderService();

    // Simple session store: sessionToken -> logged-in user (a customer's cart lives here too)
    private static Map<String, User> sessions = new HashMap<>();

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
        server.createContext("/api/products", safe(EcommerceServer::handleProducts));
        server.createContext("/api/auth/login", safe(EcommerceServer::handleLogin));
        server.createContext("/api/auth/register", safe(EcommerceServer::handleRegister));
        server.createContext("/api/cart", safe(EcommerceServer::handleCart));
        server.createContext("/api/checkout", safe(EcommerceServer::handleCheckout));
        server.createContext("/api/orders", safe(EcommerceServer::handleOrders));
        server.createContext("/api/admin", safe(EcommerceServer::handleAdmin));
        server.createContext("/api/vendor", safe(EcommerceServer::handleVendor));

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

    // Always answer the client, also when a handler fails
    static HttpHandler safe(HttpHandler handler) {
        return exchange -> {
            try {
                handler.handle(exchange);
            } catch (NumberFormatException e) {
                sendResponse(exchange, 400, "{\"error\":\"Invalid number\"}");
            } catch (RuntimeException e) {
                System.err.println("[SERVER] " + e);
                sendResponse(exchange, 500, "{\"error\":\"Server error\"}");
            }
        };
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
            sessions.put(token, user);
            String json = "{\"success\":true,\"token\":\"" + token + "\","
                    + "\"username\":\"" + escapeJson(user.getUsername()) + "\","
                    + "\"role\":\"" + user.getUserType() + "\","
                    + "\"email\":\"" + escapeJson(user.getEmail()) + "\"}";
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

        if (username.trim().isEmpty() || email.trim().isEmpty() || password.length() < 6) {
            sendResponse(exchange, 400, "{\"success\":false,\"message\":\"Username, email and a password of 6 or more characters are required.\"}");
            return;
        }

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
                if (product == null) {
                    sendResponse(exchange, 404, "{\"error\":\"Product not found\"}");
                } else if (qty < 1) {
                    sendResponse(exchange, 400, "{\"error\":\"Quantity must be 1 or more\"}");
                } else if (!customer.addToCart(product, qty)) {
                    sendResponse(exchange, 400, "{\"error\":\"Not enough stock\"}");
                } else {
                    sendResponse(exchange, 200, "{\"success\":true,\"message\":\"Added to cart.\"}");
                }
            } else if (path.contains("/remove")) {
                String productId = body.getOrDefault("productId", "");
                customer.getCart().removeItem(productId);
                sendResponse(exchange, 200, "{\"success\":true}");
            } else if (path.contains("/update")) {
                String productId = body.getOrDefault("productId", "");
                int qty = Integer.parseInt(body.getOrDefault("quantity", "1"));
                if (qty < 1) {
                    sendResponse(exchange, 400, "{\"error\":\"Quantity must be 1 or more\"}");
                    return;
                }
                customer.getCart().updateQuantity(productId, qty);
                sendResponse(exchange, 200, "{\"success\":true}");
            } else if (path.contains("/clear")) {
                customer.getCart().clear();
                sendResponse(exchange, 200, "{\"success\":true}");
            } else {
                sendResponse(exchange, 400, "{\"error\":\"Unknown cart action\"}");
            }
            return;
        }
        sendResponse(exchange, 405, "{}");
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

        User user = getUserFromSession(exchange);
        if (user == null) { sendResponse(exchange, 401, "{\"error\":\"Not authenticated\"}"); return; }

        String path = exchange.getRequestURI().getPath();

        if ("POST".equals(exchange.getRequestMethod()) && path.contains("/status")) {
            // Vendor or Admin updating order status
            if ("customer".equals(user.getUserType())) {
                sendResponse(exchange, 403, "{\"error\":\"Vendor or admin access required\"}");
                return;
            }
            Map<String, String> body = parseBody(exchange);
            String orderId = body.getOrDefault("orderId", "");
            String status  = body.getOrDefault("status", "");
            try {
                OrderStatus newStatus = OrderStatus.valueOf(status.toUpperCase());
                if (orderService.updateOrderStatus(orderId, newStatus)) {
                    sendResponse(exchange, 200, "{\"success\":true}");
                } else {
                    sendResponse(exchange, 400, "{\"error\":\"Order not found or step not allowed\"}");
                }
            } catch (IllegalArgumentException e) {
                sendResponse(exchange, 400, "{\"error\":\"Invalid status\"}");
            }
            return;
        }

        // GET orders
        List<Order> filtered = user instanceof Customer
                ? orderService.getOrdersByCustomer(((Customer) user).getCustomerId())
                : orderService.getAllOrders();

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

        if ("POST".equals(exchange.getRequestMethod()) && path.contains("/users/role")) {
            Map<String, String> body = parseBody(exchange);
            String username = body.getOrDefault("username", "");
            String error = authService.changeRole(user, username, body.getOrDefault("role", ""));
            if (error == null) {
                // The old session still has the old role, so end it
                sessions.values().removeIf(u -> u.getUsername().equals(username));
                sendResponse(exchange, 200, "{\"success\":true}");
            } else {
                sendResponse(exchange, 400, "{\"error\":\"" + error + "\"}");
            }
        } else if (path.contains("/users")) {
            StringBuilder json = new StringBuilder("[");
            List<User> userList = authService.getAllUsers();
            for (int i = 0; i < userList.size(); i++) {
                User u = userList.get(i);
                json.append("{\"username\":\"").append(escapeJson(u.getUsername()))
                    .append("\",\"email\":\"").append(escapeJson(u.getEmail()))
                    .append("\",\"role\":\"").append(u.getUserType()).append("\"}");
                if (i < userList.size() - 1) json.append(",");
            }
            json.append("]");
            sendResponse(exchange, 200, json.toString());
        } else if (path.contains("/report")) {
            List<Order> orders = orderService.getAllOrders();
            double revenue = orders.stream()
                    .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                    .mapToDouble(Order::getTotalAmount).sum();
            String json = "{\"totalOrders\":" + orders.size()
                    + ",\"totalRevenue\":" + String.format(Locale.ROOT, "%.2f", revenue)
                    + ",\"totalProducts\":" + productService.getAllProducts().size()
                    + ",\"totalUsers\":" + authService.getAllUsers().size() + "}";
            sendResponse(exchange, 200, json);
        } else {
            sendResponse(exchange, 404, "{\"error\":\"Not found\"}");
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
            List<Product> vendorProducts = productService.getProductsByVendor(vendor.getVendorId());
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < vendorProducts.size(); i++) {
                json.append(productToJson(vendorProducts.get(i)));
                if (i < vendorProducts.size() - 1) json.append(",");
            }
            json.append("]");
            sendResponse(exchange, 200, json.toString());
        } else if ("POST".equals(exchange.getRequestMethod())) {
            handleVendorChange(exchange, vendor, path, parseBody(exchange));
        } else {
            sendResponse(exchange, 404, "{\"error\":\"Not found\"}");
        }
    }

    static void handleVendorChange(HttpExchange exchange, Vendor vendor, String path,
                                   Map<String, String> body) throws IOException {
        String name = body.getOrDefault("name", "").trim();
        String description = body.getOrDefault("description", "").trim();
        double price = Double.parseDouble(body.getOrDefault("price", "0"));
        int stock = Integer.parseInt(body.getOrDefault("stock", "0"));

        boolean hasDetails = path.endsWith("/products/add") || path.endsWith("/products/update");
        if (stock < 0 || (hasDetails && (name.isEmpty() || !(price > 0) || Double.isInfinite(price)))) {
            sendResponse(exchange, 400, "{\"error\":\"Name, price above 0 and stock of 0 or more are required\"}");
            return;
        }

        if (path.endsWith("/products/add")) {
            String category = body.getOrDefault("category", "").toLowerCase();
            if (!Arrays.asList("electronics", "clothing", "digital").contains(category)) {
                sendResponse(exchange, 400, "{\"error\":\"Unknown category\"}");
                return;
            }
            Product product = productService.addProduct(category, name, price, stock, description, vendor.getVendorId());
            if (product == null) {
                sendResponse(exchange, 500, "{\"error\":\"Could not save the product\"}");
                return;
            }
            sendResponse(exchange, 200, "{\"success\":true,\"productId\":\"" + product.getProductId() + "\"}");
            return;
        }

        // The other actions change a product, which must belong to this vendor
        String productId = body.getOrDefault("productId", "");
        Product product = productService.getProductById(productId);
        if (product == null || !product.getVendorId().equals(vendor.getVendorId())) {
            sendResponse(exchange, 404, "{\"error\":\"Product not found\"}");
            return;
        }

        if (path.endsWith("/products/update")) {
            productService.updateProduct(productId, name, price, stock, description);
        } else if (path.endsWith("/products/stock")) {
            productService.updateStock(productId, stock);
        } else if (path.endsWith("/products/delete")) {
            if (!productService.deleteProduct(productId)) {
                sendResponse(exchange, 400, "{\"error\":\"This product has orders, so it cannot be deleted\"}");
                return;
            }
        } else {
            sendResponse(exchange, 404, "{\"error\":\"Not found\"}");
            return;
        }
        sendResponse(exchange, 200, "{\"success\":true}");
    }

    // ---- HELPERS ----

    static Customer getCustomerFromSession(HttpExchange exchange) {
        User user = getUserFromSession(exchange);
        return (user instanceof Customer) ? (Customer) user : null;
    }

    static User getUserFromSession(HttpExchange exchange) {
        return sessions.get(getToken(exchange));
    }

    static String getToken(HttpExchange exchange) {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return "";
    }

    // "key": "text" or "key": number / true / false / null
    private static final Pattern JSON_FIELD = Pattern.compile(
            "\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*(?:\"((?:[^\"\\\\]|\\\\.)*)\"|([^,}\\s]+))");

    /** Parses a flat JSON object into a map. */
    static Map<String, String> parseBody(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        Matcher m = JSON_FIELD.matcher(body);
        while (m.find()) {
            map.put(unescapeJson(m.group(1)), m.group(2) != null ? unescapeJson(m.group(2)) : m.group(3));
        }
        return map;
    }

    static String unescapeJson(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 >= s.length()) {
                out.append(c);
                continue;
            }
            char next = s.charAt(++i);
            switch (next) {
                case 'n': out.append('\n'); break;
                case 'r': out.append('\r'); break;
                case 't': out.append('\t'); break;
                case 'b': out.append('\b'); break;
                case 'f': out.append('\f'); break;
                case 'u':
                    if (i + 5 <= s.length() && s.substring(i + 1, i + 5).matches("[0-9a-fA-F]{4}")) {
                        out.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                        i += 4;
                    }
                    break;
                default: out.append(next);
            }
        }
        return out.toString();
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
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                .replace("\r", "\\r").replace("\t", "\\t");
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
                + "\"orderDate\":\"" + o.getOrderDate().toInstant().toString() + "\","
                + "\"shippingAddress\":\"" + escapeJson(o.getShippingAddress()) + "\","
                + "\"customerEmail\":\"" + escapeJson(o.getCustomerEmail()) + "\","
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

            // Serve files inside web/ only. Anything else (such as the database) is off limits.
            String rootPath = new File(webRoot).getCanonicalPath() + File.separator;
            if (!file.isFile() || !file.getCanonicalPath().startsWith(rootPath)) {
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
