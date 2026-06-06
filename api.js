/* Shared API client + auth/session helpers + small UI utilities.
   Loaded by every page. The JWT is kept in localStorage. */

const Auth = {
  get token() { return localStorage.getItem('ls_token'); },
  get user() { try { return JSON.parse(localStorage.getItem('ls_user')); } catch { return null; } },
  isLoggedIn() { return !!this.token; },
  hasRole(r) { const u = this.user; return u && u.role === r; },
  save(auth) {
    localStorage.setItem('ls_token', auth.token);
    localStorage.setItem('ls_user', JSON.stringify({
      userId: auth.userId, email: auth.email, fullName: auth.fullName,
      role: auth.role, streamerId: auth.streamerId,
    }));
  },
  logout() {
    localStorage.removeItem('ls_token');
    localStorage.removeItem('ls_user');
    location.href = '/index.html';
  },
};

async function api(path, { method = 'GET', body, auth = true } = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (auth && Auth.token) headers['Authorization'] = 'Bearer ' + Auth.token;
  const res = await fetch(path, {
    method, headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  if (res.status === 204) return null;
  let data = null;
  const text = await res.text();
  if (text) { try { data = JSON.parse(text); } catch { data = text; } }
  if (!res.ok) {
    const msg = (data && data.message) ? data.message : ('Request failed (' + res.status + ')');
    if (res.status === 401) { /* token invalid/expired */ }
    throw new Error(msg);
  }
  return data;
}

const API = {
  // auth
  login: (email, password) => api('/api/auth/login', { method: 'POST', auth: false, body: { email, password } }),
  register: (email, password, fullName) => api('/api/auth/register', { method: 'POST', auth: false, body: { email, password, fullName } }),
  me: () => api('/api/me'),

  // public browse
  products: () => api('/api/products', { auth: false }),
  product: (id) => api('/api/products/' + id, { auth: false }),
  streams: (status) => api('/api/streams?status=' + status, { auth: false }),
  stream: (id) => api('/api/streams/' + id, { auth: false }),

  // cart + orders (buyer)
  cart: () => api('/api/cart'),
  addToCart: (productId, quantity, sourceStreamId) => api('/api/cart/items', { method: 'POST', body: { productId, quantity, sourceStreamId } }),
  updateCart: (productId, quantity) => api('/api/cart/items/' + productId, { method: 'PUT', body: { quantity } }),
  removeFromCart: (productId) => api('/api/cart/items/' + productId, { method: 'DELETE' }),
  checkout: (streamId) => api('/api/orders/checkout', { method: 'POST', body: { streamId } }),
  buyNow: (productId, quantity, streamId) => api('/api/orders/buy-now', { method: 'POST', body: { productId, quantity, streamId } }),
  myOrders: () => api('/api/orders'),

  // reminders
  myReminders: () => api('/api/me/reminders'),
  setReminder: (streamId) => api('/api/me/reminders/' + streamId, { method: 'PUT' }),
  removeReminder: (streamId) => api('/api/me/reminders/' + streamId, { method: 'DELETE' }),

  // admin
  adminProducts: () => api('/api/admin/products'),
  createProduct: (p) => api('/api/admin/products', { method: 'POST', body: p }),
  updateProduct: (id, p) => api('/api/admin/products/' + id, { method: 'PUT', body: p }),
  deleteProduct: (id) => api('/api/admin/products/' + id, { method: 'DELETE' }),
  adminStreamers: () => api('/api/admin/streamers'),
  createStreamer: (s) => api('/api/admin/streamers', { method: 'POST', body: s }),
  approveStreamer: (id, approved) => api('/api/admin/streamers/' + id + '/approval', { method: 'PATCH', body: { approved } }),
  removeStreamer: (id) => api('/api/admin/streamers/' + id, { method: 'DELETE' }),
  scheduleStream: (s) => api('/api/admin/streams', { method: 'POST', body: s }),
  assignProducts: (id, productIds) => api('/api/admin/streams/' + id + '/products', { method: 'PUT', body: { productIds } }),
  deleteStream: (id) => api('/api/admin/streams/' + id, { method: 'DELETE' }),
  dashboard: () => api('/api/admin/dashboard'),

  // streamer
  streamerMe: () => api('/api/streamer/me'),
  myStreams: () => api('/api/streamer/streams'),
  streamerStream: (id) => api('/api/streamer/streams/' + id),
  goLive: (id) => api('/api/streamer/streams/' + id + '/go-live', { method: 'POST' }),
  endStream: (id) => api('/api/streamer/streams/' + id + '/end', { method: 'POST' }),
  setFeatured: (id, productId) => api('/api/streamer/streams/' + id + '/featured', { method: 'POST', body: { productId } }),
};

/* ---- small UI helpers ---- */
const money = (n) => '$' + Number(n).toFixed(2);
const el = (sel) => document.querySelector(sel);
const els = (sel) => Array.from(document.querySelectorAll(sel));

function fmtTime(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  return d.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });
}

let _toastTimer;
function toast(msg) {
  let t = el('#toast');
  if (!t) { t = document.createElement('div'); t.id = 'toast'; t.className = 'toast'; document.body.appendChild(t); }
  t.textContent = msg;
  t.classList.add('show');
  clearTimeout(_toastTimer);
  _toastTimer = setTimeout(() => t.classList.remove('show'), 2600);
}

function statusBadge(status) {
  if (status === 'LIVE') return '<span class="badge live"><span class="dot"></span>Live</span>';
  if (status === 'SCHEDULED') return '<span class="badge scheduled">Upcoming</span>';
  return '<span class="badge ended">Past</span>';
}

/* Renders the shared nav into #nav-mount. `active` highlights a browse tab. */
function renderNav(active) {
  const u = Auth.user;
  let right;
  if (Auth.isLoggedIn()) {
    const consoleLink =
      u.role === 'ADMIN' ? '<a class="navlink" href="/admin.html">Admin</a>' :
      u.role === 'STREAMER' ? '<a class="navlink" href="/streamer.html">Streamer</a>' : '';
    right = `
      ${consoleLink}
      <a class="navlink" href="/index.html#cart" onclick="openCart && openCart();return false;">Cart</a>
      <a class="navlink" href="/orders.html">Orders</a>
      <span class="navlink">${u.fullName.split(' ')[0]}</span>
      <button class="btn sm" onclick="Auth.logout()">Logout</button>`;
  } else {
    right = `<a class="navlink" href="/login.html">Log in</a>`;
  }
  el('#nav-mount').innerHTML = `
    <div class="nav">
      <a class="brand" href="/index.html">Live<span>Shop</span></a>
      <div class="links">
        <a class="navlink ${active==='LIVE'?'tab active':''}" href="/index.html?tab=LIVE">Live</a>
        <a class="navlink ${active==='SCHEDULED'?'tab active':''}" href="/index.html?tab=SCHEDULED">Upcoming</a>
        <a class="navlink ${active==='ENDED'?'tab active':''}" href="/index.html?tab=ENDED">Past</a>
      </div>
      <div class="spacer"></div>
      ${right}
    </div>`;
}

function requireRole(role) {
  if (!Auth.isLoggedIn()) { location.href = '/login.html'; return false; }
  if (!Auth.hasRole(role)) { document.body.innerHTML = '<div class="container"><div class="panel">Access denied. This area requires the ' + role + ' role.</div></div>'; return false; }
  return true;
}
