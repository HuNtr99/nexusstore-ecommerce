/**
 * Nexus Store — Frontend Application (app.js)
 * FIXED VERSION — All use cases fully implemented
 *
 * Fixes applied:
 * 1. Vendor order status update (UC9 — Fulfill Orders) with action buttons
 * 2. Payment validation — blocks empty/invalid fields before processing
 * 3. Product image upload via base64 FileReader
 * 4. Stock editing — inline edit modal with save to state
 * 5. Stock quantity field on product creation
 * 6. UC9 — full Fulfill Orders page with Mark Shipped/Delivered/Cancel
 * 7. UC10 — Generate System Reports with PDF export (jsPDF)
 * 8. Admin role management — change user roles in-app
 */

// ============================================================
// STATE
// ============================================================
const API_BASE = 'http://localhost:8080/api';

let state = {
  user:            null,
  token:           null,
  cart:            { items: [], totalAmount: 0 },
  products:        [],
  orders:          [],       // all orders (vendor/admin view)
  users:           [],       // admin user list
  selectedPayment: 'creditcard',
  uploadedImageB64: null,    // base64 image for new product
  editingProduct:   null,    // product being edited
};

// ============================================================
// INIT
// ============================================================
document.addEventListener('DOMContentLoaded', () => {
  const savedToken = localStorage.getItem('nexus_token');
  const savedUser  = localStorage.getItem('nexus_user');
  if (savedToken && savedUser) {
    state.token = savedToken;
    state.user  = JSON.parse(savedUser);
    updateNavForUser();
    if (state.user.role === 'customer') refreshCart();
  }
  // Load demo products immediately — no server required
  const demoProds = getDemoProducts();
  state.products = demoProds;
  renderProductGrid('featured-grid', demoProds.slice(0, 4));
  // Try live API
  loadFeaturedProducts();
  loadAllProducts();
});

// ============================================================
// ROUTING
// ============================================================
function showPage(pageName) {
  const authPages = ['cart','orders','dashboard','fulfill-orders'];
  if (authPages.includes(pageName) && !state.user) {
    openModal('login-modal');
    showToast('Please sign in first', 'info');
    return;
  }
  document.querySelectorAll('.page').forEach(p => p.classList.remove('active'));
  const target = document.getElementById('page-' + pageName);
  if (target) target.classList.add('active');

  document.querySelectorAll('.nav-links a').forEach(a => a.classList.remove('active'));
  const navItem = document.getElementById('nav-' + pageName);
  if (navItem) navItem.classList.add('active');

  window.scrollTo(0, 0);

  if (pageName === 'cart')           renderCart();
  if (pageName === 'orders')         loadOrders();
  if (pageName === 'dashboard')      loadDashboard();
  if (pageName === 'shop')           loadAllProducts();
  if (pageName === 'fulfill-orders') loadFulfillOrders();

  document.getElementById('main-footer').style.display =
    ['dashboard','fulfill-orders'].includes(pageName) ? 'none' : 'block';
}

// ============================================================
// AUTH
// ============================================================
async function doLogin() {
  const username = document.getElementById('login-username').value.trim();
  const password = document.getElementById('login-password').value;
  if (!username || !password) { showAlert('login-alert','Please enter username and password.','error'); return; }

  try {
    const res = await apiPost('/auth/login', { username, password });
    if (res.success) {
      state.token = res.token;
      state.user  = { username: res.username, role: res.role, email: res.email };
      localStorage.setItem('nexus_token', state.token);
      localStorage.setItem('nexus_user', JSON.stringify(state.user));
      closeModal('login-modal');
      updateNavForUser();
      if (state.user.role === 'customer') await refreshCart();
      showToast(`Welcome back, ${res.username}!`, 'success');
      showPage(getRoleHomePage(res.role));
    } else {
      showAlert('login-alert', res.message || 'Invalid credentials.', 'error');
    }
  } catch (e) {
    // Demo login — works without Java server
    demoLogin(username, password);
  }
}

function demoLogin(username, password) {
  const accounts = {
    'john_doe':    { password:'password123', role:'customer', email:'john@email.com' },
    'tech_store':  { password:'vendor123',   role:'vendor',   email:'tech@store.com' },
    'fashion_hub': { password:'vendor123',   role:'vendor',   email:'fashion@hub.com' },
    'admin':       { password:'admin123',    role:'admin',    email:'admin@store.com' },
  };
  const acct = accounts[username];
  if (acct && acct.password === password) {
    state.token = 'DEMO-TOKEN-' + Date.now();
    state.user  = { username, role: acct.role, email: acct.email };
    localStorage.setItem('nexus_token', state.token);
    localStorage.setItem('nexus_user', JSON.stringify(state.user));
    closeModal('login-modal');
    updateNavForUser();
    showToast(`Welcome back, ${username}! (Demo Mode)`, 'success');
    showPage(getRoleHomePage(acct.role));
  } else {
    showAlert('login-alert', 'Invalid username or password.', 'error');
  }
}

async function doRegister() {
  const username = document.getElementById('reg-username').value.trim();
  const email    = document.getElementById('reg-email').value.trim();
  const password = document.getElementById('reg-password').value;
  const address  = document.getElementById('reg-address').value.trim();
  if (!username || !email || !password) { showAlert('register-alert','Please fill in all fields.','error'); return; }
  if (password.length < 6) { showAlert('register-alert','Password must be at least 6 characters.','error'); return; }
  try {
    const res = await apiPost('/auth/register', { username, email, password, address });
    if (res.success) { closeModal('register-modal'); showToast('Account created! Please sign in.','success'); openModal('login-modal'); }
    else showAlert('register-alert', res.message || 'Username already taken.', 'error');
  } catch (e) {
    // Demo register
    closeModal('register-modal');
    showToast('Account created (Demo)! Please sign in.','success');
    openModal('login-modal');
    document.getElementById('login-username').value = username;
    document.getElementById('login-password').value = password;
  }
}

function logout() {
  state.user = null; state.token = null;
  state.cart = { items: [], totalAmount: 0 };
  state.orders = []; state.users = [];
  localStorage.removeItem('nexus_token');
  localStorage.removeItem('nexus_user');
  updateNavForUser();
  showPage('home');
  showToast('Signed out', 'info');
}

function getRoleHomePage(role) {
  return (role === 'vendor' || role === 'admin') ? 'dashboard' : 'home';
}

function updateNavForUser() {
  const loggedIn = !!state.user;
  document.getElementById('nav-auth').style.display  = loggedIn ? 'none' : 'flex';
  document.getElementById('nav-user').style.display  = loggedIn ? 'flex' : 'none';
  document.getElementById('nav-orders').style.display    = loggedIn ? '' : 'none';
  document.getElementById('nav-dashboard').style.display = loggedIn ? '' : 'none';
  document.getElementById('nav-fulfill').style.display   =
    (loggedIn && state.user.role === 'vendor') ? '' : 'none';
  if (loggedIn) {
    document.getElementById('user-avatar-nav').textContent = state.user.username.substring(0,2).toUpperCase();
    document.getElementById('user-name-nav').textContent   = state.user.username;
  }
}

// ============================================================
// PRODUCTS
// ============================================================
async function loadFeaturedProducts() {
  try {
    const products = await apiGet('/products');
    state.products = products;
    renderProductGrid('featured-grid', products.slice(0,4));
  } catch(e) { /* already showing demo products */ }
}

async function loadAllProducts() {
  try {
    const products = await apiGet('/products');
    state.products = products;
    renderProductGrid('shop-grid', products);
  } catch(e) {
    renderProductGrid('shop-grid', state.products);
  }
}

function renderProductGrid(containerId, products) {
  const el = document.getElementById(containerId);
  if (!el) return;
  if (!products || !products.length) {
    el.innerHTML = `<div class="empty-state"><div class="empty-icon">📦</div><h3>No products found</h3><p>Try a different search or category</p></div>`;
    return;
  }
  el.innerHTML = products.map(p => productCardHTML(p)).join('');
}

function productCardHTML(p) {
  const emoji = getCategoryEmoji(p.category);
  const imgContent = p.imageUrl
    ? `<img src="${p.imageUrl}" alt="${escHtml(p.name)}" onerror="this.parentElement.innerHTML='<span style=\\'font-size:52px\\'>${emoji}</span>'">`
    : `<span style="font-size:52px">${emoji}</span>`;
  const stockBadge = p.stock === 0 ? '<span class="product-badge" style="background:var(--danger)">Out of Stock</span>'
    : p.stock < 10 ? '<span class="product-badge">Low Stock</span>' : '';
  return `
    <div class="product-card" onclick="viewProduct('${p.productId}')">
      <div class="product-img">${imgContent}${stockBadge}</div>
      <div class="product-info">
        <div class="product-category">${p.category}</div>
        <div class="product-name">${escHtml(p.name)}</div>
        <div class="product-desc">${escHtml(p.description)}</div>
        <div class="product-footer">
          <span class="product-price">$${p.price.toFixed(2)}</span>
          <button class="add-to-cart-btn"
            onclick="event.stopPropagation();quickAddToCart('${p.productId}','${escHtml(p.name)}')"
            title="Add to Cart" ${p.stock===0?'disabled style="opacity:.4;cursor:not-allowed"':''}>+</button>
        </div>
      </div>
    </div>`;
}

function getCategoryEmoji(cat) {
  return { 'Electronics':'💻','Clothing':'👕','Digital':'📦' }[cat] || '🛍';
}

function viewProduct(productId) {
  const product = state.products.find(p => p.productId === productId);
  if (!product) { showToast('Product not found','error'); return; }
  const emoji = getCategoryEmoji(product.category);
  const imgContent = product.imageUrl
    ? `<img src="${product.imageUrl}" alt="${escHtml(product.name)}" style="width:100%;height:100%;object-fit:contain;" onerror="this.parentElement.innerHTML='<span style=\\'font-size:80px\\'>${emoji}</span>'">`
    : `<span style="font-size:80px">${emoji}</span>`;

  document.getElementById('product-modal-content').innerHTML = `
    <div style="display:grid;grid-template-columns:1fr 1fr;gap:24px;align-items:start">
      <div style="aspect-ratio:1;background:linear-gradient(135deg,#0f0f1a,#0f3460);border-radius:16px;
                  border:1px solid var(--border);display:flex;align-items:center;justify-content:center;overflow:hidden">
        ${imgContent}
      </div>
      <div>
        <div class="product-category">${product.category}</div>
        <h2 style="font-size:22px;font-weight:600;margin:8px 0;letter-spacing:-0.5px">${escHtml(product.name)}</h2>
        <p style="color:var(--text-secondary);font-size:14px;line-height:1.6;margin-bottom:16px">${escHtml(product.description)}</p>
        <div style="font-size:28px;font-weight:600;margin-bottom:12px">$${product.price.toFixed(2)}</div>
        <div style="font-size:13px;margin-bottom:20px">
          ${product.stock > 0
            ? `<span style="color:var(--success)">✓ In Stock — ${product.stock} units available</span>`
            : `<span style="color:var(--danger)">✗ Out of Stock</span>`}
        </div>
        <button class="btn btn-primary" style="width:100%"
          onclick="quickAddToCart('${product.productId}','${escHtml(product.name)}');closeModal('product-modal')"
          ${product.stock===0?'disabled style="opacity:.5;cursor:not-allowed"':''}>
          ${product.stock===0 ? 'Out of Stock' : 'Add to Cart'}
        </button>
      </div>
    </div>`;
  openModal('product-modal');
}

async function searchProducts(keyword) {
  if (!keyword.trim()) { renderProductGrid('shop-grid', state.products); return; }
  const filtered = state.products.filter(p =>
    p.name.toLowerCase().includes(keyword.toLowerCase()) ||
    p.category.toLowerCase().includes(keyword.toLowerCase()) ||
    (p.description||'').toLowerCase().includes(keyword.toLowerCase())
  );
  renderProductGrid('shop-grid', filtered);
}

function filterCategory(category, el) {
  document.querySelectorAll('.filter-chips .chip').forEach(c => c.classList.remove('active'));
  el.classList.add('active');
  const filtered = category === 'all' ? state.products
    : state.products.filter(p => p.category === category);
  renderProductGrid('shop-grid', filtered);
}

// ============================================================
// CART
// ============================================================
async function quickAddToCart(productId, name) {
  if (!state.user) { openModal('login-modal'); showToast('Please sign in to add items','info'); return; }
  if (state.user.role !== 'customer') { showToast('Only customers can add items to cart','info'); return; }
  const product = state.products.find(p => p.productId === productId);
  if (!product) return;
  if (product.stock === 0) { showToast('This product is out of stock','error'); return; }

  try {
    const res = await apiPost('/cart/add', { productId, quantity:'1' }, true);
    if (res.success) { await refreshCart(); showToast(`${name} added to cart ✓`,'success'); return; }
  } catch(e) { /* fall through to demo */ }

  // Demo mode
  const existing = state.cart.items.find(i => i.productId === productId);
  if (existing) existing.quantity++;
  else state.cart.items.push({ productId, name: product.name, price: product.price, quantity:1, subtotal: product.price });
  state.cart.totalAmount = state.cart.items.reduce((s,i) => s + i.price*i.quantity, 0);
  updateCartBadge();
  showToast(`${name} added to cart ✓`, 'success');
}

async function refreshCart() {
  if (!state.user || state.user.role !== 'customer') return;
  try { state.cart = await apiGet('/cart', true); updateCartBadge(); } catch(e) { updateCartBadge(); }
}

function updateCartBadge() {
  const count = state.cart.items ? state.cart.items.length : 0;
  const badge = document.getElementById('cart-count');
  badge.style.display = count > 0 ? 'flex' : 'none';
  badge.textContent = count;
}

async function renderCart() {
  await refreshCart();
  const container = document.getElementById('cart-container');
  const items = state.cart.items || [];
  if (items.length === 0) {
    container.innerHTML = `<div class="empty-state">
      <div class="empty-icon">🛒</div><h3>Your cart is empty</h3>
      <p>Add products to get started</p><br>
      <button class="btn btn-primary" onclick="showPage('shop')">Browse Products</button>
    </div>`;
    return;
  }
  const total = state.cart.totalAmount || items.reduce((s,i) => s+i.price*i.quantity, 0);
  container.innerHTML = `
    <div class="cart-items-list">${items.map(item => cartItemHTML(item)).join('')}</div>
    <div class="order-summary-card">
      <div class="summary-title">Order Summary</div>
      ${items.map(i => `<div class="summary-row"><span>${escHtml(i.name)} × ${i.quantity}</span><span>$${(i.price*i.quantity).toFixed(2)}</span></div>`).join('')}
      <div class="summary-row"><span>Shipping</span><span style="color:var(--success)">Free</span></div>
      <div class="summary-row total"><span>Total</span><span>$${total.toFixed(2)}</span></div>
      <button class="btn btn-primary" style="width:100%;margin-top:20px" onclick="openCheckout()">
        Proceed to Checkout →
      </button>
      <button class="btn btn-secondary" style="width:100%;margin-top:8px" onclick="showPage('shop')">
        Continue Shopping
      </button>
    </div>`;
}

function cartItemHTML(item) {
  const emoji = getCategoryEmoji((state.products.find(p=>p.productId===item.productId)||{}).category||'');
  return `
    <div class="cart-item-card">
      <div class="cart-item-icon">${emoji}</div>
      <div class="cart-item-info">
        <div class="cart-item-name">${escHtml(item.name)}</div>
        <div class="cart-item-price">$${item.price.toFixed(2)} each</div>
      </div>
      <div class="qty-control">
        <button class="qty-btn" onclick="changeQty('${item.productId}',${item.quantity-1})">−</button>
        <span class="qty-value">${item.quantity}</span>
        <button class="qty-btn" onclick="changeQty('${item.productId}',${item.quantity+1})">+</button>
      </div>
      <div class="cart-item-subtotal">$${(item.price*item.quantity).toFixed(2)}</div>
      <button class="remove-btn" onclick="removeFromCart('${item.productId}')">🗑</button>
    </div>`;
}

async function changeQty(productId, newQty) {
  if (newQty <= 0) { removeFromCart(productId); return; }
  const item = state.cart.items.find(i => i.productId === productId);
  if (item) item.quantity = newQty;
  state.cart.totalAmount = state.cart.items.reduce((s,i) => s+i.price*i.quantity, 0);
  try { await apiPost('/cart/update', { productId, quantity: String(newQty) }, true); } catch(e) {}
  renderCart();
}

async function removeFromCart(productId) {
  state.cart.items = state.cart.items.filter(i => i.productId !== productId);
  state.cart.totalAmount = state.cart.items.reduce((s,i) => s+i.price*i.quantity, 0);
  try { await apiPost('/cart/remove', { productId }, true); } catch(e) {}
  updateCartBadge();
  renderCart();
  showToast('Item removed','info');
}

// ============================================================
// CHECKOUT — FIX #2: Full payment validation
// ============================================================
function openCheckout() {
  if (!state.cart.items || state.cart.items.length === 0) {
    showToast('Your cart is empty','error'); return;
  }
  const items = state.cart.items;
  const total = state.cart.totalAmount || items.reduce((s,i) => s+i.price*i.quantity,0);
  document.getElementById('checkout-summary').innerHTML = items.map(i =>
    `<div style="font-size:13px;color:var(--text-secondary);display:flex;justify-content:space-between;margin-bottom:4px">
      <span>${escHtml(i.name)} × ${i.quantity}</span><span>$${(i.price*i.quantity).toFixed(2)}</span>
    </div>`).join('');
  document.getElementById('checkout-total').textContent = total.toFixed(2);
  document.getElementById('checkout-alert').innerHTML = '';
  // Reset to credit card
  selectPayment('creditcard');
  // Clear previous payment fields
  ['card-number','card-expiry','card-cvv','paypal-email','bank-account','bank-name'].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.value = '';
  });
  openModal('checkout-modal');
}

function selectPayment(method) {
  state.selectedPayment = method;
  document.querySelectorAll('.payment-option').forEach(el => el.classList.remove('selected'));
  document.getElementById('pay-' + method).classList.add('selected');
  document.getElementById('fields-creditcard').style.display  = method === 'creditcard'   ? '' : 'none';
  document.getElementById('fields-paypal').style.display      = method === 'paypal'        ? '' : 'none';
  document.getElementById('fields-banktransfer').style.display = method === 'banktransfer' ? '' : 'none';
}

// FIX #2: validate payment fields before proceeding
function validatePaymentFields() {
  if (state.selectedPayment === 'creditcard') {
    const num    = document.getElementById('card-number').value.replace(/\s/g,'');
    const expiry = document.getElementById('card-expiry').value.trim();
    const cvv    = document.getElementById('card-cvv').value.trim();
    if (!num || num.length < 13) {
      showAlert('checkout-alert','Please enter a valid card number (13-16 digits).','error'); return false;
    }
    if (!expiry || !/^\d{2}\/\d{2,4}$/.test(expiry)) {
      showAlert('checkout-alert','Please enter expiry date in MM/YY format.','error'); return false;
    }
    if (!cvv || cvv.length < 3) {
      showAlert('checkout-alert','Please enter a valid CVV (3 digits).','error'); return false;
    }
    // Check expiry not in past
    const [mm, yy] = expiry.split('/');
    const exp = new Date(2000 + parseInt(yy), parseInt(mm) - 1, 1);
    if (exp < new Date()) {
      showAlert('checkout-alert','This card has expired. Please use a different card.','error'); return false;
    }
  }
  if (state.selectedPayment === 'paypal') {
    const email = document.getElementById('paypal-email').value.trim();
    if (!email || !email.includes('@')) {
      showAlert('checkout-alert','Please enter a valid PayPal email address.','error'); return false;
    }
  }
  if (state.selectedPayment === 'banktransfer') {
    const account = document.getElementById('bank-account').value.trim();
    const bank    = document.getElementById('bank-name').value.trim();
    if (!account) {
      showAlert('checkout-alert','Please enter your bank account number.','error'); return false;
    }
    if (!bank) {
      showAlert('checkout-alert','Please enter your bank name.','error'); return false;
    }
  }
  return true;
}

async function doCheckout() {
  // FIX #2: Validate FIRST before processing
  if (!validatePaymentFields()) return;

  const btn = document.getElementById('pay-btn');
  btn.disabled = true;
  btn.innerHTML = '<span class="spinner"></span> Processing Payment...';
  document.getElementById('checkout-alert').innerHTML = '';

  let paymentDetail1 = '', paymentDetail2 = '';
  if (state.selectedPayment === 'creditcard') {
    const num    = document.getElementById('card-number').value.replace(/\s/g,'');
    const expiry = document.getElementById('card-expiry').value;
    const cvv    = document.getElementById('card-cvv').value;
    paymentDetail1 = `${num},${expiry},${cvv}`;
  } else if (state.selectedPayment === 'paypal') {
    paymentDetail1 = document.getElementById('paypal-email').value.trim();
  } else {
    paymentDetail1 = document.getElementById('bank-account').value.trim();
    paymentDetail2 = document.getElementById('bank-name').value.trim();
  }

  try {
    const res = await apiPost('/checkout', {
      paymentMethod: state.selectedPayment, paymentDetail1, paymentDetail2
    }, true);
    btn.disabled = false; btn.innerHTML = 'Place Order & Pay';
    if (res.success) {
      closeModal('checkout-modal');
      state.cart = { items:[], totalAmount:0 };
      updateCartBadge();
      // Add demo order to state
      addDemoOrder(res.orderId || 'ORD-'+Date.now(), res.total || 0);
      showToast(`✓ Order placed! ID: ${res.orderId}`,'success');
      showPage('orders');
    } else {
      showAlert('checkout-alert', res.message || 'Payment declined. Please try again.','error');
    }
  } catch(e) {
    btn.disabled = false; btn.innerHTML = 'Place Order & Pay';
    // Demo checkout — simulate success
    const total = state.cart.totalAmount;
    const orderId = 'ORD-' + Date.now();
    closeModal('checkout-modal');
    addDemoOrder(orderId, total);
    state.cart = { items:[], totalAmount:0 };
    updateCartBadge();
    showToast(`✓ Order placed! ID: ${orderId}`,'success');
    showPage('orders');
  }
}

// ============================================================
// DEMO ORDERS (in-memory for demo mode)
// ============================================================
let demoOrders = [
  { orderId:'ORD-DEMO-001', status:'CONFIRMED',  totalAmount:1549.98, orderDate: new Date(Date.now()-86400000*3).toISOString(), shippingAddress:'123 Main St', customerEmail:'john@email.com', itemCount:2 },
  { orderId:'ORD-DEMO-002', status:'SHIPPED',    totalAmount:249.99,  orderDate: new Date(Date.now()-86400000*1).toISOString(), shippingAddress:'123 Main St', customerEmail:'john@email.com', itemCount:1 },
];

function addDemoOrder(orderId, total) {
  demoOrders.unshift({
    orderId, status:'CONFIRMED',
    totalAmount: total,
    orderDate: new Date().toISOString(),
    shippingAddress: state.user?.address || '123 Main St',
    customerEmail: state.user?.email || '',
    itemCount: state.cart.items?.length || 1
  });
}

// ============================================================
// ORDERS PAGE — Customer view
// ============================================================
async function loadOrders() {
  const container = document.getElementById('orders-content');
  container.innerHTML = '<div class="empty-state"><div class="spinner"></div></div>';

  let orders = [];
  try {
    orders = await apiGet('/orders', true);
  } catch(e) {
    orders = demoOrders;
  }

  if (!orders || orders.length === 0) {
    container.innerHTML = `<div class="empty-state">
      <div class="empty-icon">📋</div><h3>No orders yet</h3>
      <p>Place your first order to see it here</p><br>
      <button class="btn btn-primary" onclick="showPage('shop')">Start Shopping</button>
    </div>`;
    return;
  }

  container.innerHTML = `
    <table class="data-table">
      <thead><tr>
        <th>Order ID</th><th>Date</th><th>Items</th><th>Total</th><th>Status</th><th>Shipping Address</th>
      </tr></thead>
      <tbody>
        ${orders.map(o => `
          <tr>
            <td><code style="color:var(--accent);font-size:11px">${o.orderId}</code></td>
            <td style="color:var(--text-secondary)">${new Date(o.orderDate).toLocaleDateString()}</td>
            <td>${o.itemCount} item(s)</td>
            <td style="font-weight:600">$${Number(o.totalAmount).toFixed(2)}</td>
            <td><span class="badge badge-${o.status.toLowerCase()}">${o.status}</span></td>
            <td style="color:var(--text-secondary);font-size:12px">${o.shippingAddress||'—'}</td>
          </tr>`).join('')}
      </tbody>
    </table>`;
}

// ============================================================
// FIX #1 & #6: FULFILL ORDERS — Vendor page with action buttons
// Use Case 9: Fulfill Orders
// ============================================================
async function loadFulfillOrders() {
  const container = document.getElementById('fulfill-orders-content');
  if (!container) return;
  container.innerHTML = '<div class="empty-state"><div class="spinner"></div></div>';

  let orders = [];
  try {
    orders = await apiGet('/orders', true);
  } catch(e) {
    // Demo orders for vendor — show all demo orders
    orders = demoOrders.map(o => ({ ...o }));
  }

  if (!orders || orders.length === 0) {
    container.innerHTML = `<div class="empty-state">
      <div class="empty-icon">📦</div><h3>No orders to fulfill</h3>
      <p>Orders placed by customers will appear here</p>
    </div>`;
    return;
  }

  container.innerHTML = `
    <div style="margin-bottom:16px">
      <div class="alert alert-info" style="margin-bottom:0">
        ℹ Orders from customers appear here. Use action buttons to update status.
        The Observer Pattern automatically notifies customers via Email & SMS on each update.
      </div>
    </div>
    <table class="data-table">
      <thead><tr>
        <th>Order ID</th><th>Date</th><th>Customer</th><th>Total</th><th>Status</th><th>Actions (UC9)</th>
      </tr></thead>
      <tbody id="fulfill-tbody">
        ${orders.map(o => fulfillOrderRowHTML(o)).join('')}
      </tbody>
    </table>`;
}

function fulfillOrderRowHTML(o) {
  const status = o.status.toUpperCase();
  const actions = getFulfillActions(o.orderId, status);
  return `
    <tr id="row-${o.orderId}">
      <td><code style="color:var(--accent);font-size:11px">${o.orderId}</code></td>
      <td style="color:var(--text-secondary)">${new Date(o.orderDate).toLocaleDateString()}</td>
      <td style="font-size:12px">${o.customerEmail||'customer@email.com'}</td>
      <td style="font-weight:600">$${Number(o.totalAmount).toFixed(2)}</td>
      <td><span class="badge badge-${status.toLowerCase()}" id="badge-${o.orderId}">${status}</span></td>
      <td id="actions-${o.orderId}">${actions}</td>
    </tr>`;
}

// FIX #6: Action buttons per status — follows UC9 use case table exactly
function getFulfillActions(orderId, status) {
  const btnStyle = 'padding:4px 10px;font-size:11px;margin:2px';
  switch(status) {
    case 'PENDING':
      return `
        <button class="btn btn-primary" style="${btnStyle}" onclick="updateOrderStatus('${orderId}','CONFIRMED')">✓ Confirm</button>
        <button class="btn btn-danger"  style="${btnStyle}" onclick="updateOrderStatus('${orderId}','CANCELLED')">✕ Cancel</button>`;
    case 'CONFIRMED':
      return `
        <button class="btn btn-primary" style="${btnStyle}" onclick="updateOrderStatus('${orderId}','SHIPPED')">🚚 Mark Shipped</button>
        <button class="btn btn-danger"  style="${btnStyle}" onclick="updateOrderStatus('${orderId}','CANCELLED')">✕ Cancel</button>`;
    case 'SHIPPED':
      return `
        <button class="btn btn-primary" style="${btnStyle};background:var(--success)" onclick="updateOrderStatus('${orderId}','DELIVERED')">✓ Mark Delivered</button>
        <span style="color:var(--text-muted);font-size:11px">In transit</span>`;
    case 'DELIVERED':
      return `<span style="color:var(--success);font-size:12px">✓ Fulfilled</span>`;
    case 'CANCELLED':
      return `<span style="color:var(--danger);font-size:12px">✕ Cancelled</span>`;
    default:
      return `<button class="btn btn-secondary" style="${btnStyle}" onclick="updateOrderStatus('${orderId}','CONFIRMED')">Process</button>`;
  }
}

// FIX #1: Actual vendor order status update
async function updateOrderStatus(orderId, newStatus) {
  const confirmMsg = {
    'CONFIRMED': 'Confirm this order?',
    'SHIPPED':   'Mark order as Shipped? This will notify the customer.',
    'DELIVERED': 'Mark order as Delivered?',
    'CANCELLED': 'Cancel this order? This cannot be undone.'
  }[newStatus] || 'Update order status?';

  if (!confirm(confirmMsg)) return;

  try {
    await apiPost('/orders/status', { orderId, status: newStatus }, true);
  } catch(e) { /* demo mode — update locally */ }

  // Update demo orders in memory
  const order = demoOrders.find(o => o.orderId === orderId);
  if (order) order.status = newStatus;

  // Observer Pattern notification simulation
  const notifications = {
    'CONFIRMED': `📧 Email + 📱 SMS sent to customer: "Order ${orderId} has been confirmed!"`,
    'SHIPPED':   `📧 Email + 📱 SMS sent to customer: "Order ${orderId} has been shipped!"`,
    'DELIVERED': `📧 Email + 📱 SMS sent to customer: "Order ${orderId} has been delivered!"`,
    'CANCELLED': `📧 Email + 📱 SMS sent to customer: "Order ${orderId} has been cancelled."`
  };

  showToast(`Status updated to ${newStatus}`, 'success');

  // Show Observer Pattern notification banner
  const container = document.getElementById('fulfill-orders-content');
  const banner = document.createElement('div');
  banner.className = 'alert alert-success';
  banner.style.cssText = 'position:fixed;top:70px;left:50%;transform:translateX(-50%);z-index:999;min-width:420px;text-align:center';
  banner.innerHTML = `✓ Observer Pattern fired! ${notifications[newStatus] || 'Status updated.'}`;
  document.body.appendChild(banner);
  setTimeout(() => banner.remove(), 4000);

  // Update the row in-place without full reload
  const badge = document.getElementById('badge-' + orderId);
  const actionsEl = document.getElementById('actions-' + orderId);
  if (badge) { badge.className = `badge badge-${newStatus.toLowerCase()}`; badge.textContent = newStatus; }
  if (actionsEl) actionsEl.innerHTML = getFulfillActions(orderId, newStatus);
}

// ============================================================
// DASHBOARD (Role-Based)
// ============================================================
async function loadDashboard() {
  if (!state.user) return;
  const container = document.getElementById('dashboard-content');
  if (state.user.role === 'admin')  { loadAdminDashboard(container); return; }
  if (state.user.role === 'vendor') { loadVendorDashboard(container); return; }
  loadCustomerDashboard(container);
}

// ============================================================
// FIX #4, #5: VENDOR DASHBOARD — Edit stock, stock on create
// ============================================================
async function loadVendorDashboard(container) {
  let products = [];
  try { products = await apiGet('/vendor/products', true); }
  catch(e) { products = state.products.filter(p => p.vendorId === 'U002' || p.vendorId === 'U004'); }

  // Also update state.products so edits are reflected globally
  state.vendorProducts = products;

  container.innerHTML = `
    <div style="margin-bottom:32px;display:flex;align-items:flex-start;justify-content:space-between;flex-wrap:wrap;gap:16px">
      <div>
        <div class="section-label">// Vendor Dashboard</div>
        <h2 class="section-title">My Store — ${escHtml(state.user.username)}</h2>
        <p style="color:var(--text-muted);margin-top:6px">Factory Pattern: Electronics / Clothing / Digital product types</p>
      </div>
      <div style="display:flex;gap:8px">
        <button class="btn btn-secondary" onclick="showPage('fulfill-orders')">📦 Fulfill Orders</button>
        <button class="btn btn-primary" onclick="openModal('add-product-modal')">+ Add Product</button>
      </div>
    </div>

    <div class="stats-grid" style="margin-bottom:32px">
      <div class="stat-card">
        <div class="stat-label">My Products</div>
        <div class="stat-value">${products.length}</div>
        <div class="stat-sub">Listed in catalog</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Total Stock</div>
        <div class="stat-value">${products.reduce((s,p) => s + (p.stock||0), 0)}</div>
        <div class="stat-sub">Units available</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Low Stock</div>
        <div class="stat-value" style="color:var(--warning)">${products.filter(p => p.stock < 10).length}</div>
        <div class="stat-sub">Need restocking</div>
      </div>
    </div>

    <div class="section-label" style="margin-bottom:16px">// Product Listings — Use Case 7 & 8</div>
    <table class="data-table">
      <thead><tr>
        <th>Image</th><th>Product</th><th>Category</th><th>Price</th><th>Stock</th><th>Actions</th>
      </tr></thead>
      <tbody>
        ${products.map(p => `
          <tr id="vrow-${p.productId}">
            <td>
              <div style="width:44px;height:44px;border-radius:8px;background:linear-gradient(135deg,#0f0f1a,#0f3460);
                          display:flex;align-items:center;justify-content:center;font-size:20px;overflow:hidden">
                ${p.imageUrl
                  ? `<img src="${p.imageUrl}" style="width:100%;height:100%;object-fit:cover" onerror="this.parentElement.textContent='${getCategoryEmoji(p.category)}'">`
                  : getCategoryEmoji(p.category)}
              </div>
            </td>
            <td style="font-weight:500">${escHtml(p.name)}</td>
            <td><span class="badge badge-customer">${p.category}</span></td>
            <td>$${p.price.toFixed(2)}</td>
            <td>
              <div style="display:flex;align-items:center;gap:6px">
                <span id="stock-val-${p.productId}" style="color:${p.stock<10?'var(--warning)':'var(--text-primary)'};font-weight:500">${p.stock}</span>
                <button onclick="openEditStock('${p.productId}','${escHtml(p.name)}',${p.stock})"
                  style="padding:2px 8px;font-size:10px;border-radius:4px;background:var(--bg-secondary);
                         border:1px solid var(--border);color:var(--text-secondary);cursor:pointer">Edit</button>
              </div>
            </td>
            <td>
              <button class="btn btn-secondary" style="padding:4px 10px;font-size:11px;margin:2px"
                onclick="openEditProduct('${p.productId}')">✏ Edit</button>
              <button class="btn btn-danger" style="padding:4px 10px;font-size:11px;margin:2px"
                onclick="deleteProduct('${p.productId}')">🗑 Delete</button>
            </td>
          </tr>`).join('')}
      </tbody>
    </table>`;
}

// FIX #4: Open inline stock edit
function openEditStock(productId, name, currentStock) {
  state.editingProduct = productId;
  document.getElementById('edit-stock-name').textContent = name;
  document.getElementById('edit-stock-value').value = currentStock;
  openModal('edit-stock-modal');
}

function saveStockEdit() {
  const newStock = parseInt(document.getElementById('edit-stock-value').value);
  if (isNaN(newStock) || newStock < 0) {
    showAlert('edit-stock-alert','Stock cannot be negative.','error'); return;
  }
  const productId = state.editingProduct;
  // Update in state.products
  const prod = state.products.find(p => p.productId === productId);
  if (prod) prod.stock = newStock;
  // Update in vendorProducts
  if (state.vendorProducts) {
    const vp = state.vendorProducts.find(p => p.productId === productId);
    if (vp) vp.stock = newStock;
  }
  // Update the table cell in-place
  const stockVal = document.getElementById('stock-val-' + productId);
  if (stockVal) {
    stockVal.textContent = newStock;
    stockVal.style.color = newStock < 10 ? 'var(--warning)' : 'var(--text-primary)';
  }
  // Try API
  apiPost('/vendor/products/stock', { productId, stock: String(newStock) }, true).catch(()=>{});
  closeModal('edit-stock-modal');
  showToast(`Stock updated to ${newStock} units`, 'success');
}

// Open edit product modal (name, price, description)
function openEditProduct(productId) {
  const prod = state.products.find(p => p.productId === productId);
  if (!prod) return;
  state.editingProduct = productId;
  document.getElementById('edit-prod-name').value  = prod.name;
  document.getElementById('edit-prod-price').value = prod.price;
  document.getElementById('edit-prod-stock').value = prod.stock;
  document.getElementById('edit-prod-desc').value  = prod.description || '';
  document.getElementById('edit-prod-alert').innerHTML = '';
  state.uploadedImageB64 = prod.imageUrl || null;
  openModal('edit-product-modal');
}

function saveEditProduct() {
  const name  = document.getElementById('edit-prod-name').value.trim();
  const price = parseFloat(document.getElementById('edit-prod-price').value);
  const stock = parseInt(document.getElementById('edit-prod-stock').value);
  const desc  = document.getElementById('edit-prod-desc').value.trim();
  if (!name) { showAlert('edit-prod-alert','Product name is required.','error'); return; }
  if (isNaN(price)||price<=0) { showAlert('edit-prod-alert','Enter a valid price.','error'); return; }
  if (isNaN(stock)||stock<0) { showAlert('edit-prod-alert','Stock cannot be negative.','error'); return; }

  const productId = state.editingProduct;
  const prod = state.products.find(p => p.productId === productId);
  if (prod) {
    prod.name = name; prod.price = price; prod.stock = stock;
    prod.description = desc;
    if (state.uploadedImageB64) prod.imageUrl = state.uploadedImageB64;
  }
  apiPost('/vendor/products/update', { productId, name, price: String(price), stock: String(stock), description: desc }, true).catch(()=>{});
  closeModal('edit-product-modal');
  showToast('Product updated successfully','success');
  loadDashboard();
}

// ============================================================
// FIX #3: Product image upload (base64 FileReader)
// ============================================================
function handleImageUpload(input, previewId, labelId) {
  const file = input.files[0];
  if (!file) return;
  if (file.size > 2 * 1024 * 1024) {
    showToast('Image must be under 2MB','error'); return;
  }
  if (!file.type.startsWith('image/')) {
    showToast('Please select a valid image file','error'); return;
  }
  const reader = new FileReader();
  reader.onload = (e) => {
    state.uploadedImageB64 = e.target.result; // base64 data URL
    const preview = document.getElementById(previewId);
    if (preview) {
      preview.innerHTML = `<img src="${e.target.result}" style="width:80px;height:80px;object-fit:cover;border-radius:8px">`;
    }
    const label = document.getElementById(labelId);
    if (label) label.textContent = file.name;
    showToast('Image uploaded ✓','success');
  };
  reader.readAsDataURL(file);
}

// FIX #5: Add product with stock quantity
async function doAddProduct() {
  const name     = document.getElementById('new-product-name').value.trim();
  const category = document.getElementById('new-product-category').value;
  const price    = parseFloat(document.getElementById('new-product-price').value);
  const stock    = parseInt(document.getElementById('new-product-stock').value);
  const desc     = document.getElementById('new-product-desc').value.trim();

  if (!name)          { showAlert('add-product-alert','Product name is required.','error'); return; }
  if (isNaN(price)||price<=0) { showAlert('add-product-alert','Enter a valid price greater than 0.','error'); return; }
  if (isNaN(stock)||stock<0)  { showAlert('add-product-alert','Initial stock cannot be negative.','error'); return; }

  const newProduct = {
    productId: `PROD-${Date.now()}`,
    name, category: category.charAt(0).toUpperCase() + category.slice(1),
    price, stock,
    description: desc || `${name} — ${category}`,
    vendorId: 'U002',
    imageUrl: state.uploadedImageB64 || ''
  };

  try {
    const res = await apiPost('/vendor/products/add', {
      name, category, price: String(price), stock: String(stock), description: desc
    }, true);
    if (res.success) newProduct.productId = res.productId;
  } catch(e) { /* demo mode */ }

  // Add to local state
  state.products.push(newProduct);

  closeModal('add-product-modal');
  state.uploadedImageB64 = null;
  // Reset form
  ['new-product-name','new-product-price','new-product-stock','new-product-desc'].forEach(id => {
    const el = document.getElementById(id); if (el) el.value = '';
  });
  document.getElementById('add-product-preview').innerHTML = '';
  document.getElementById('add-product-img-label').textContent = 'Click to upload image (optional)';

  showToast(`✓ "${name}" added via ${category.charAt(0).toUpperCase()+category.slice(1)}Factory!`,'success');
  loadDashboard();
}

async function deleteProduct(productId) {
  if (!confirm('Delete this product? This cannot be undone.')) return;
  state.products = state.products.filter(p => p.productId !== productId);
  try { await apiPost('/vendor/products/delete', { productId }, true); } catch(e) {}
  showToast('Product deleted','info');
  loadDashboard();
}

// ============================================================
// FIX #7: ADMIN DASHBOARD — Generate reports + PDF export
// Use Case 10: Generate System Reports
// ============================================================
async function loadAdminDashboard(container) {
  let report = { totalOrders:0, totalRevenue:0, totalProducts:0, totalUsers:0 };
  let users  = [];
  try { report = await apiGet('/admin/report', true); }
  catch(e) { report = { totalOrders: demoOrders.length, totalRevenue: demoOrders.reduce((s,o)=>s+o.totalAmount,0), totalProducts: state.products.length, totalUsers: 4 }; }
  try { users = await apiGet('/admin/users', true); }
  catch(e) {
    users = [
      { username:'john_doe',    email:'john@email.com',    role:'customer' },
      { username:'tech_store',  email:'tech@store.com',    role:'vendor'   },
      { username:'fashion_hub', email:'fashion@hub.com',   role:'vendor'   },
      { username:'admin',       email:'admin@store.com',   role:'admin'    },
    ];
  }
  state.users = users;

  container.innerHTML = `
    <div style="margin-bottom:32px">
      <div class="section-label">// Admin Dashboard — Use Cases 10 & 12</div>
      <h2 class="section-title">System Overview</h2>
    </div>

    <!-- Stats -->
    <div class="stats-grid" style="margin-bottom:40px">
      <div class="stat-card">
        <div class="stat-label">Total Orders</div>
        <div class="stat-value">${report.totalOrders}</div>
        <div class="stat-sub">↑ This month</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Total Revenue</div>
        <div class="stat-value">$${Number(report.totalRevenue).toLocaleString('en',{minimumFractionDigits:2,maximumFractionDigits:2})}</div>
        <div class="stat-sub">↑ Growing</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Products</div>
        <div class="stat-value">${report.totalProducts}</div>
        <div class="stat-sub">In catalog</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Registered Users</div>
        <div class="stat-value">${report.totalUsers}</div>
        <div class="stat-sub">All roles</div>
      </div>
    </div>

    <!-- Generate Report (UC10) -->
    <div style="margin-bottom:32px">
      <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:16px">
        <div class="section-label">// Generate System Reports — UC10</div>
        <div style="display:flex;gap:8px">
          <select id="report-type" class="form-select" style="width:200px;padding:6px 12px">
            <option value="sales">Sales Report</option>
            <option value="users">User Audit Report</option>
            <option value="inventory">Inventory Report</option>
            <option value="full">Full System Report</option>
          </select>
          <button class="btn btn-secondary" onclick="generateReport()">📊 Generate</button>
          <button class="btn btn-primary" onclick="exportReportPDF()">⬇ Export PDF</button>
        </div>
      </div>
      <div id="report-output" style="display:none;background:var(--bg-card);border:1px solid var(--border);
        border-radius:var(--radius-md);padding:24px;margin-top:16px"></div>
    </div>

    <!-- User Management (UC12) -->
    <div>
      <div class="section-label" style="margin-bottom:16px">// Manage User Accounts — UC12</div>
      <table class="data-table">
        <thead><tr><th>Username</th><th>Email</th><th>Role</th><th>Change Role</th><th>Actions</th></tr></thead>
        <tbody id="users-tbody">
          ${users.map(u => adminUserRowHTML(u)).join('')}
        </tbody>
      </table>
    </div>`;
}

function adminUserRowHTML(u) {
  const roles = ['customer','vendor','admin'];
  const roleOptions = roles.map(r =>
    `<option value="${r}" ${r===u.role?'selected':''}>${r.charAt(0).toUpperCase()+r.slice(1)}</option>`
  ).join('');
  return `
    <tr id="user-row-${u.username}">
      <td style="font-weight:500">${u.username}</td>
      <td style="color:var(--text-secondary)">${u.email}</td>
      <td><span class="badge badge-${u.role}" id="role-badge-${u.username}">${u.role}</span></td>
      <td>
        <select id="role-select-${u.username}" class="form-select" style="padding:4px 8px;font-size:12px;width:120px">
          ${roleOptions}
        </select>
      </td>
      <td style="display:flex;gap:6px;flex-wrap:wrap">
        <button class="btn btn-primary" style="padding:4px 10px;font-size:11px"
          onclick="changeUserRole('${u.username}')">✓ Save Role</button>
        <button class="btn btn-danger" style="padding:4px 10px;font-size:11px"
          onclick="lockUserAccount('${u.username}')">🔒 Lock</button>
      </td>
    </tr>`;
}

// FIX #8: Admin role management — actually changes roles in state
async function changeUserRole(username) {
  const select = document.getElementById('role-select-' + username);
  const newRole = select.value;
  const user = state.users.find(u => u.username === username);
  if (!user) return;

  // Protect: cannot remove last admin
  if (user.role === 'admin' && newRole !== 'admin') {
    const adminCount = state.users.filter(u => u.role === 'admin').length;
    if (adminCount <= 1) {
      showToast('Cannot remove the last admin account.','error'); return;
    }
  }
  // Protect: cannot change own account
  if (username === state.user.username) {
    showToast('You cannot change your own role.','error'); return;
  }

  user.role = newRole;
  // Update badge
  const badge = document.getElementById('role-badge-' + username);
  if (badge) { badge.className = `badge badge-${newRole}`; badge.textContent = newRole; }

  try { await apiPost('/admin/users/role', { username, role: newRole }, true); } catch(e) {}
  showToast(`✓ ${username} role changed to ${newRole}`,'success');
}

function lockUserAccount(username) {
  if (username === state.user.username) { showToast('You cannot lock your own account.','error'); return; }
  if (confirm(`Lock account for "${username}"? They will not be able to log in.`)) {
    const row = document.getElementById('user-row-' + username);
    if (row) row.style.opacity = '0.4';
    showToast(`Account "${username}" locked (Demo)`, 'info');
  }
}

// FIX #7: Generate report content
function generateReport() {
  const type = document.getElementById('report-type').value;
  const output = document.getElementById('report-output');
  output.style.display = 'block';
  const date = new Date().toLocaleDateString();
  const time = new Date().toLocaleTimeString();

  const revenue = demoOrders.reduce((s,o) => s+o.totalAmount, 0);
  const statusCounts = {};
  demoOrders.forEach(o => { statusCounts[o.status] = (statusCounts[o.status]||0)+1; });

  let content = '';
  if (type === 'sales' || type === 'full') {
    content += `
      <div style="margin-bottom:24px">
        <div style="font-size:13px;font-weight:600;color:var(--text-muted);text-transform:uppercase;letter-spacing:1px;margin-bottom:12px">
          Sales Report
        </div>
        <div class="stats-grid">
          <div class="stat-card"><div class="stat-label">Total Revenue</div><div class="stat-value">$${revenue.toFixed(2)}</div></div>
          <div class="stat-card"><div class="stat-label">Total Orders</div><div class="stat-value">${demoOrders.length}</div></div>
          <div class="stat-card"><div class="stat-label">Avg Order Value</div><div class="stat-value">$${demoOrders.length?(revenue/demoOrders.length).toFixed(2):'0'}</div></div>
        </div>
        <table class="data-table" style="margin-top:12px">
          <thead><tr><th>Status</th><th>Count</th><th>% of Orders</th></tr></thead>
          <tbody>
            ${Object.entries(statusCounts).map(([s,c]) => `
              <tr><td><span class="badge badge-${s.toLowerCase()}">${s}</span></td>
                  <td>${c}</td>
                  <td>${((c/demoOrders.length)*100).toFixed(1)}%</td></tr>`).join('')}
          </tbody>
        </table>
      </div>`;
  }
  if (type === 'users' || type === 'full') {
    const roleCounts = {};
    state.users.forEach(u => { roleCounts[u.role] = (roleCounts[u.role]||0)+1; });
    content += `
      <div style="margin-bottom:24px">
        <div style="font-size:13px;font-weight:600;color:var(--text-muted);text-transform:uppercase;letter-spacing:1px;margin-bottom:12px">
          User Audit Report
        </div>
        <table class="data-table">
          <thead><tr><th>Role</th><th>Count</th></tr></thead>
          <tbody>${Object.entries(roleCounts).map(([r,c]) =>
            `<tr><td><span class="badge badge-${r}">${r}</span></td><td>${c}</td></tr>`).join('')}
          </tbody>
        </table>
      </div>`;
  }
  if (type === 'inventory' || type === 'full') {
    const lowStock = state.products.filter(p => p.stock < 10);
    content += `
      <div style="margin-bottom:24px">
        <div style="font-size:13px;font-weight:600;color:var(--text-muted);text-transform:uppercase;letter-spacing:1px;margin-bottom:12px">
          Inventory Report
        </div>
        <table class="data-table">
          <thead><tr><th>Product</th><th>Category</th><th>Stock</th><th>Status</th></tr></thead>
          <tbody>
            ${state.products.map(p => `
              <tr>
                <td>${escHtml(p.name)}</td>
                <td>${p.category}</td>
                <td style="color:${p.stock<10?'var(--warning)':'var(--text-primary)'};font-weight:500">${p.stock}</td>
                <td>${p.stock===0?'<span class="badge badge-cancelled">Out of Stock</span>'
                    :p.stock<10?'<span class="badge badge-pending">Low Stock</span>'
                    :'<span class="badge badge-confirmed">OK</span>'}</td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>`;
  }

  output.innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:20px">
      <div>
        <div style="font-size:18px;font-weight:600">Nexus Store — ${type.charAt(0).toUpperCase()+type.slice(1)} Report</div>
        <div style="font-size:12px;color:var(--text-muted);margin-top:4px">Generated: ${date} ${time} | Admin: ${state.user.username}</div>
      </div>
    </div>
    ${content}`;

  showToast('Report generated ✓', 'success');
}

// FIX #7: Export report as PDF
async function exportReportPDF() {
  const output = document.getElementById('report-output');
  if (output.style.display === 'none' || !output.innerHTML.trim()) {
    generateReport();
  }

  showToast('Preparing PDF...', 'info');

  try {
    // Use jsPDF from CDN (loaded in HTML head)
    if (typeof window.jspdf === 'undefined') {
      throw new Error('jsPDF not loaded');
    }
    const { jsPDF } = window.jspdf;
    const doc = new jsPDF({ orientation:'portrait', unit:'mm', format:'a4' });

    const type = document.getElementById('report-type').value;
    const date = new Date().toLocaleString();
    const revenue = demoOrders.reduce((s,o)=>s+o.totalAmount,0);

    // Header
    doc.setFillColor(0,0,0);
    doc.rect(0,0,210,40,'F');
    doc.setTextColor(255,255,255);
    doc.setFontSize(20); doc.setFont('helvetica','bold');
    doc.text('NEXUS STORE', 14, 18);
    doc.setFontSize(11); doc.setFont('helvetica','normal');
    doc.text(`${type.charAt(0).toUpperCase()+type.slice(1)} System Report`, 14, 28);
    doc.setFontSize(9);
    doc.text(`Generated: ${date} | Admin: ${state.user.username}`, 14, 36);

    let y = 50;

    // Summary section
    doc.setTextColor(0,113,227);
    doc.setFontSize(12); doc.setFont('helvetica','bold');
    doc.text('EXECUTIVE SUMMARY', 14, y); y += 8;

    doc.setTextColor(50,50,50); doc.setFontSize(10); doc.setFont('helvetica','normal');
    const summary = [
      ['Total Orders',   String(demoOrders.length)],
      ['Total Revenue',  `$${revenue.toFixed(2)}`],
      ['Total Products', String(state.products.length)],
      ['Total Users',    String(state.users.length)],
    ];
    summary.forEach(([label,val]) => {
      doc.setFont('helvetica','bold');   doc.text(label + ':', 14, y);
      doc.setFont('helvetica','normal'); doc.text(val, 70, y);
      y += 7;
    });

    y += 6;
    doc.setDrawColor(200,200,200); doc.line(14, y, 196, y); y += 8;

    // Orders table
    if (type === 'sales' || type === 'full') {
      doc.setTextColor(0,113,227); doc.setFontSize(12); doc.setFont('helvetica','bold');
      doc.text('ORDER DETAILS', 14, y); y += 8;
      // Table header
      doc.setFillColor(20,20,20); doc.rect(14, y-4, 182, 8, 'F');
      doc.setTextColor(255,255,255); doc.setFontSize(9);
      ['Order ID','Date','Total','Status'].forEach((h,i) => {
        doc.text(h, [14,70,120,160][i], y);
      });
      y += 6;
      doc.setTextColor(50,50,50); doc.setFont('helvetica','normal');
      demoOrders.forEach((o,idx) => {
        if (y > 270) { doc.addPage(); y = 20; }
        if (idx%2===0) { doc.setFillColor(245,245,245); doc.rect(14,y-4,182,7,'F'); }
        doc.text(o.orderId.substring(0,18), 14, y);
        doc.text(new Date(o.orderDate).toLocaleDateString(), 70, y);
        doc.text(`$${Number(o.totalAmount).toFixed(2)}`, 120, y);
        doc.text(o.status, 160, y);
        y += 7;
      });
    }

    y += 8;
    if (type === 'inventory' || type === 'full') {
      if (y > 230) { doc.addPage(); y = 20; }
      doc.setTextColor(0,113,227); doc.setFontSize(12); doc.setFont('helvetica','bold');
      doc.text('INVENTORY REPORT', 14, y); y += 8;
      doc.setFillColor(20,20,20); doc.rect(14,y-4,182,8,'F');
      doc.setTextColor(255,255,255); doc.setFontSize(9);
      ['Product','Category','Stock','Status'].forEach((h,i) => doc.text(h,[14,90,130,160][i],y));
      y += 6;
      doc.setTextColor(50,50,50); doc.setFont('helvetica','normal');
      state.products.forEach((p,idx) => {
        if (y > 270) { doc.addPage(); y = 20; }
        if (idx%2===0) { doc.setFillColor(245,245,245); doc.rect(14,y-4,182,7,'F'); }
        doc.text(p.name.substring(0,30), 14, y);
        doc.text(p.category, 90, y);
        doc.text(String(p.stock), 130, y);
        const st = p.stock===0?'Out of Stock':p.stock<10?'Low Stock':'OK';
        doc.text(st, 160, y);
        y += 7;
      });
    }

    // Footer
    doc.setFontSize(8); doc.setTextColor(150,150,150);
    doc.text('Nexus Store System Report | CSE 6234 Software Design | Group_4_TT3L | MMU', 14, 287);
    doc.text(`Page 1`, 190, 287, { align:'right' });

    doc.save(`NexusStore_${type}_Report_${new Date().toISOString().slice(0,10)}.pdf`);
    showToast('PDF exported successfully ✓','success');
  } catch(err) {
    // Fallback: plain text download
    exportReportTXT();
  }
}

function exportReportTXT() {
  const type = document.getElementById('report-type')?.value || 'full';
  const date = new Date().toLocaleString();
  const revenue = demoOrders.reduce((s,o)=>s+o.totalAmount,0);
  let content = `NEXUS STORE — SYSTEM REPORT\n`;
  content += `Type: ${type.toUpperCase()}\nGenerated: ${date}\nAdmin: ${state.user.username}\n`;
  content += `${'='.repeat(50)}\n\n`;
  content += `SUMMARY\n${'─'.repeat(30)}\n`;
  content += `Total Orders  : ${demoOrders.length}\n`;
  content += `Total Revenue : $${revenue.toFixed(2)}\n`;
  content += `Total Products: ${state.products.length}\n`;
  content += `Total Users   : ${state.users.length}\n\n`;
  content += `ORDERS\n${'─'.repeat(30)}\n`;
  demoOrders.forEach(o => {
    content += `${o.orderId} | ${new Date(o.orderDate).toLocaleDateString()} | $${Number(o.totalAmount).toFixed(2)} | ${o.status}\n`;
  });
  content += `\nINVENTORY\n${'─'.repeat(30)}\n`;
  state.products.forEach(p => {
    content += `${p.name.padEnd(35)} | ${p.category.padEnd(12)} | Stock: ${p.stock}\n`;
  });
  content += `\n${'='.repeat(50)}\nCSE 6234 Software Design | Group_4_TT3L | MMU\n`;
  const blob = new Blob([content], {type:'text/plain'});
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = `NexusStore_Report_${new Date().toISOString().slice(0,10)}.txt`;
  a.click();
  showToast('Report exported as TXT','success');
}

// ============================================================
// CUSTOMER DASHBOARD
// ============================================================
function loadCustomerDashboard(container) {
  const cartCount = state.cart.items?.length || 0;
  const orderCount = demoOrders.filter(o => o.customerEmail === state.user?.email).length;
  container.innerHTML = `
    <div style="margin-bottom:32px">
      <div class="section-label">// Customer Dashboard</div>
      <h2 class="section-title">Welcome, ${escHtml(state.user.username)}!</h2>
      <p style="color:var(--text-muted);margin-top:6px">Your shopping overview</p>
    </div>
    <div class="stats-grid">
      <div class="stat-card" onclick="showPage('shop')" style="cursor:pointer">
        <div class="stat-label">Browse Catalog</div>
        <div class="stat-value">🛍</div>
        <div class="stat-sub">${state.products.length} products available</div>
      </div>
      <div class="stat-card" onclick="showPage('cart')" style="cursor:pointer">
        <div class="stat-label">My Cart</div>
        <div class="stat-value">${cartCount}</div>
        <div class="stat-sub">${cartCount===0?'Empty':'Items ready for checkout'}</div>
      </div>
      <div class="stat-card" onclick="showPage('orders')" style="cursor:pointer">
        <div class="stat-label">My Orders</div>
        <div class="stat-value">${orderCount}</div>
        <div class="stat-sub">Click to view order history</div>
      </div>
    </div>`;
}

// ============================================================
// AI CHATBOT
// ============================================================
let chatOpen = false;
function toggleChatbot() {
  chatOpen = !chatOpen;
  document.getElementById('chatbot-window').classList.toggle('open', chatOpen);
  if (chatOpen) document.getElementById('chat-input').focus();
}

async function sendChat() {
  const input = document.getElementById('chat-input');
  const message = input.value.trim();
  if (!message) return;
  input.value = ''; input.style.height = 'auto';
  appendChatMsg(message, 'user');
  const typingId = showTyping();
  try {
    const response = await fetch('https://api.anthropic.com/v1/messages', {
      method:'POST',
      headers:{'Content-Type':'application/json'},
      body: JSON.stringify({
        model:'claude-sonnet-4-20250514',
        max_tokens:800,
        system:`You are the Nexus Store AI assistant. ONLY answer questions about this e-commerce store.
Topics you can help with:
- Products: MacBook Pro $1999.99, iPhone 15 Pro $1099.99, AirPods Pro $249.99, Apple Watch Series 9 $399.99, iPad Pro $1099.99, Classic Oxford Shirt $89.99, Tech Jacket $199.99, Java Design Patterns Course $49.99
- Orders: status flow PENDING→CONFIRMED→SHIPPED→DELIVERED, cancellation
- Cart: add/remove/update items, checkout process
- Payment methods: Credit Card, PayPal, Bank Transfer (Strategy Pattern)
- Delivery: Free standard shipping 3-5 days, express 1-2 days for $9.99
- Returns: 30-day return policy
- Accounts: Customer/Vendor/Admin roles, registration, login
- Design patterns: Strategy (payment), Observer (notifications), Factory (products)
For anything unrelated to this store, say: "I can only help with Nexus Store questions. Please ask about products, orders, payment, or delivery! 😊"
Be friendly and concise.`,
        messages:[{role:'user', content:message}]
      })
    });
    removeTyping(typingId);
    if (response.ok) {
      const data = await response.json();
      appendChatMsg(data.content[0].text, 'bot');
    } else {
      appendChatMsg(getFallbackResponse(message), 'bot');
    }
  } catch(e) {
    removeTyping(typingId);
    appendChatMsg(getFallbackResponse(message), 'bot');
  }
}

function getFallbackResponse(msg) {
  const m = msg.toLowerCase();
  if (m.includes('hello')||m.includes('hi')||m.includes('hey'))
    return "Hello! 👋 I'm your Nexus Store assistant. Ask me about products, orders, cart, payment, or delivery!";
  if (m.includes('price')||m.includes('cost')||m.includes('how much'))
    return "Products range from $49.99 (Digital) to $1,999.99 (MacBook Pro). iPhone 15 Pro: $1,099.99 | AirPods Pro: $249.99 | Apple Watch: $399.99 💻";
  if (m.includes('pay'))
    return "We support 3 payment methods via our Strategy Pattern: 💳 Credit Card, 🅿️ PayPal, and 🏦 Bank Transfer. All require valid payment details.";
  if (m.includes('order')||m.includes('track'))
    return "Orders follow: PENDING → CONFIRMED → SHIPPED → DELIVERED. Each status change sends Email + SMS notifications (Observer Pattern)! Check 'Orders' page. 📦";
  if (m.includes('deliver')||m.includes('ship'))
    return "Free standard shipping (3-5 days) on all orders! Express delivery (1-2 days) for $9.99. 🚚";
  if (m.includes('return')||m.includes('refund'))
    return "We offer a 30-day return policy on all products. Contact support to initiate a return. 🔄";
  if (m.includes('cart')||m.includes('add'))
    return "Click '+' on any product to add it to cart, or open the product and click 'Add to Cart'. Must be signed in as a Customer. 🛒";
  if (m.includes('vendor')||m.includes('sell'))
    return "Vendors can log in to manage products, update stock, and fulfill orders. Products are created using Factory Pattern (Electronics/Clothing/Digital). 🏪";
  if (m.includes('admin'))
    return "Admins can manage users (change roles), generate reports (Sales/Inventory/Users), and export them as PDF. 👑";
  if (m.includes('pattern')||m.includes('design'))
    return "We use 3 design patterns: 1️⃣ Strategy (payment methods) 2️⃣ Observer (order notifications) 3️⃣ Factory (product creation). Also follow all 5 SOLID principles!";
  return "I can help with products, orders, cart, payments, and delivery at Nexus Store. Could you be more specific? 😊";
}

function appendChatMsg(text, sender) {
  const container = document.getElementById('chat-messages');
  const now = new Date().toLocaleTimeString([],{hour:'2-digit',minute:'2-digit'});
  const div = document.createElement('div');
  div.className = `chat-msg ${sender}`;
  div.innerHTML = `<div class="chat-bubble">${escHtml(text).replace(/\n/g,'<br>')}</div><div class="chat-time">${now}</div>`;
  container.appendChild(div);
  container.scrollTop = container.scrollHeight;
}
function showTyping() {
  const id = 'typing-'+Date.now();
  const div = document.createElement('div');
  div.id = id; div.className = 'typing-indicator';
  div.innerHTML = '<div class="typing-dot"></div><div class="typing-dot"></div><div class="typing-dot"></div>';
  document.getElementById('chat-messages').appendChild(div);
  document.getElementById('chat-messages').scrollTop = 9999;
  return id;
}
function removeTyping(id) { const el=document.getElementById(id); if(el) el.remove(); }

// ============================================================
// MODAL HELPERS
// ============================================================
function openModal(id) { document.getElementById(id).classList.add('open'); document.body.style.overflow='hidden'; }
function closeModal(id) { document.getElementById(id).classList.remove('open'); document.body.style.overflow=''; }
function closeModalOutside(e, id) { if(e.target.id===id) closeModal(id); }

// ============================================================
// TOAST
// ============================================================
function showToast(message, type='info') {
  const container = document.getElementById('toast-container');
  const toast = document.createElement('div');
  toast.className = `toast toast-${type}`;
  toast.textContent = message;
  container.appendChild(toast);
  setTimeout(() => { toast.style.opacity='0'; toast.style.transition='0.3s'; setTimeout(()=>toast.remove(),300); }, 3200);
}
function showAlert(containerId, message, type) {
  const icons={success:'✓',error:'✕',info:'ℹ'};
  const el = document.getElementById(containerId);
  if(el) el.innerHTML = `<div class="alert alert-${type}">${icons[type]} ${message}</div>`;
}

// ============================================================
// API HELPERS
// ============================================================
async function apiGet(path, auth=false) {
  const headers={'Content-Type':'application/json'};
  if(auth && state.token) headers['Authorization']='Bearer '+state.token;
  const res = await fetch(API_BASE+path, {headers});
  if(!res.ok) throw new Error('API '+res.status);
  return res.json();
}
async function apiPost(path, data, auth=false) {
  const headers={'Content-Type':'application/json'};
  if(auth && state.token) headers['Authorization']='Bearer '+state.token;
  const res = await fetch(API_BASE+path, {method:'POST', headers, body:JSON.stringify(data)});
  return res.json();
}

// ============================================================
// DEMO DATA
// ============================================================
function getDemoProducts() {
  return [
    {productId:'PROD001',name:'MacBook Pro 14"',     description:'Apple M3 Pro chip, 18GB RAM, 512GB SSD. The ultimate laptop for professionals.',        price:1999.99,stock:50, category:'Electronics',imageUrl:'',vendorId:'U002'},
    {productId:'PROD002',name:'iPhone 15 Pro',        description:'Titanium design, A17 Pro chip, 48MP camera system. The most advanced iPhone ever.',       price:1099.99,stock:80, category:'Electronics',imageUrl:'',vendorId:'U002'},
    {productId:'PROD003',name:'AirPods Pro (2nd Gen)',description:'Active Noise Cancellation, Adaptive Audio, MagSafe Charging Case.',                        price:249.99, stock:120,category:'Electronics',imageUrl:'',vendorId:'U002'},
    {productId:'PROD004',name:'Apple Watch Series 9', description:'Advanced health sensors, Always-On Retina display, Carbon neutral.',                       price:399.99, stock:60, category:'Electronics',imageUrl:'',vendorId:'U002'},
    {productId:'PROD005',name:'iPad Pro 12.9"',       description:'M2 chip, Liquid Retina XDR display, Thunderbolt connectivity.',                            price:1099.99,stock:40, category:'Electronics',imageUrl:'',vendorId:'U002'},
    {productId:'PROD006',name:'Classic Oxford Shirt', description:'Premium 100% cotton, tailored fit, wrinkle-resistant. Perfect for any occasion.',          price:89.99,  stock:200,category:'Clothing',   imageUrl:'',vendorId:'U004'},
    {productId:'PROD007',name:'Minimalist Tech Jacket',description:'Water-resistant, lightweight, zip pockets, perfect for travel.',                          price:199.99, stock:75, category:'Clothing',   imageUrl:'',vendorId:'U004'},
    {productId:'PROD008',name:'Java Design Patterns', description:'Complete guide to SOLID principles and GoF design patterns. 12 hours of content.',         price:49.99,  stock:9999,category:'Digital',  imageUrl:'',vendorId:'U002'},
  ];
}

// ============================================================
// UTILITIES
// ============================================================
function escHtml(str) {
  if(!str) return '';
  return String(str).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;').replace(/'/g,'&#39;');
}
