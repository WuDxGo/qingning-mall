import crypto from 'node:crypto';

const SSO = 'http://localhost:9000';
const GW = process.env.MALL_GATEWAY_URL || 'http://localhost:8080';
const WEB = process.env.MALL_WEB_URL || 'http://localhost:5174';
const CLIENT_ID = 'qingning-mall-spa';
const REDIRECT = WEB + '/oauth/callback';
const SCOPE = 'openid profile email read write';

function b64url(buf) {
  return buf.toString('base64').replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}
function log(...a) { console.log(...a); }
function assert(cond, msg) { if (!cond) { console.error('ASSERT FAIL:', msg); process.exitCode = 1; throw new Error(msg); } }

class Jar {
  constructor() { this.cookies = new Map(); }
  store(res) {
    const list = res.headers.getSetCookie ? res.headers.getSetCookie() : [];
    for (const c of list) {
      const [pair] = c.split(';');
      const idx = pair.indexOf('=');
      const k = pair.slice(0, idx).trim();
      const v = pair.slice(idx + 1).trim();
      if (v === '' || /Max-Age=0/i.test(c)) this.cookies.delete(k); else this.cookies.set(k, v);
    }
  }
  header() { return [...this.cookies.entries()].map(([k, v]) => k + '=' + v).join('; '); }
  async fetch(url, opts = {}) {
    const headers = { ...(opts.headers || {}) };
    const cookie = this.header();
    if (cookie) headers.Cookie = cookie;
    const res = await fetch(url, { ...opts, headers, redirect: 'manual' });
    this.store(res);
    return res;
  }
}

const verifier = b64url(crypto.randomBytes(48));
const challenge = b64url(crypto.createHash('sha256').update(verifier).digest());
const state = b64url(crypto.randomBytes(12));

const authUrl = new URL(SSO + '/oauth2/authorize');
authUrl.search = new URLSearchParams({
  response_type: 'code', client_id: CLIENT_ID, scope: SCOPE,
  redirect_uri: REDIRECT, state, code_challenge: challenge, code_challenge_method: 'S256'
}).toString();

const jar = new Jar();
let res = await jar.fetch(authUrl.toString());
log('authorize (no session):', res.status, res.headers.get('location'));
const loginUrl = res.headers.get('location');
assert(res.status === 302 && loginUrl && loginUrl.includes('/login'), 'expected redirect to /login');

res = await jar.fetch(SSO + '/login');
let html = await res.text();
const csrfMatch = html.match(/name="_csrf"[^>]*value="([^"]+)"/) || html.match(/value="([^"]+)"[^>]*name="_csrf"/);
assert(csrfMatch, 'csrf token not found in login page');
const csrf = csrfMatch[1];
log('login page:', res.status, 'csrf len', csrf.length);

res = await jar.fetch(SSO + '/login', {
  method: 'POST',
  headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
  body: new URLSearchParams({ username: 'user', password: 'User@123456', _csrf: csrf }).toString()
});
log('login submit:', res.status, res.headers.get('location'));
assert([302, 303].includes(res.status), 'login failed');

res = await jar.fetch(authUrl.toString());
let loc = res.headers.get('location');
log('authorize (logged in):', res.status, loc ? loc.slice(0, 120) : res.status);
if (res.status === 200) {
  const page = await res.text();
  log('consent page snippet:', page.replace(/\s+/g, ' ').slice(0, 600));
}
assert(res.status === 302 && loc, 'expected redirect with code');
const cb = new URL(loc);
const code = cb.searchParams.get('code');
assert(code, 'no code in redirect: ' + loc);
assert(cb.searchParams.get('state') === state, 'state mismatch');
log('got authorization code, state ok');

res = await fetch(GW + '/oauth2/token', {
  method: 'POST',
  headers: { 'Content-Type': 'application/x-www-form-urlencoded', Cookie: jar.header() },
  body: new URLSearchParams({
    grant_type: 'authorization_code', code, redirect_uri: REDIRECT,
    client_id: CLIENT_ID, code_verifier: verifier
  }).toString()
});
const tokenText = await res.text();
log('token status:', res.status);
assert(res.status === 200, 'token exchange failed: ' + tokenText.slice(0, 400));
const tokens = JSON.parse(tokenText);
log('token keys:', Object.keys(tokens).join(','), 'expires_in', tokens.expires_in);
const accessToken = tokens.access_token;
assert(accessToken, 'no access_token');

const auth = { Authorization: 'Bearer ' + accessToken };
res = await fetch(GW + '/userinfo', { headers: auth });
const userinfo = await res.json();
log('userinfo:', res.status, JSON.stringify({ sub: userinfo.sub, name: userinfo.name, nickname: userinfo.nickname, email: userinfo.email }));

res = await fetch(GW + '/api/cart', { headers: auth });
let cart = await res.json();
log('cart initial:', res.status, 'items', cart.items.length);
assert(res.status === 200, 'cart 401?');

// add product 1 sku 11 x2
res = await fetch(GW + '/api/cart/items', { method: 'POST', headers: { ...auth, 'Content-Type': 'application/json' }, body: JSON.stringify({ productId: 1, skuId: 11, quantity: 2 }) });
cart = await res.json();
log('cart add:', res.status, 'items', cart.items.length, 'qty', cart.totalQuantity, 'amount', cart.selectedAmount);
assert(res.status === 200 || res.status === 201, 'add cart failed: ' + JSON.stringify(cart).slice(0, 300));

const cartItem = cart.items.find(i => i.skuId === 11) || cart.items[0];
assert(cartItem && cartItem.id, 'no cart item id');

// addresses
res = await fetch(GW + '/api/addresses', { headers: auth });
let addresses = await res.json();
log('addresses initial:', res.status, addresses.length);
if (addresses.length === 0) {
  res = await fetch(GW + '/api/addresses', { method: 'POST', headers: { ...auth, 'Content-Type': 'application/json' }, body: JSON.stringify({ receiver: '测试用户', phone: '13800138000', province: '浙江省', city: '杭州市', district: '西湖区', detail: '文三路 100 号', tag: '家', isDefault: true }) });
  addresses = await res.json();
  log('address create:', res.status, addresses.length);
}
const addr = addresses.find(a => a.isDefault) || addresses[0];
assert(addr && addr.id, 'no address');

// create order from cart
res = await fetch(GW + '/api/orders', { method: 'POST', headers: { ...auth, 'Content-Type': 'application/json' }, body: JSON.stringify({ cartItemIds: [cartItem.id], addressId: addr.id, remark: 'e2e 测试订单' }) });
let order = await res.json();
log('order create:', res.status, JSON.stringify({ id: order.id, status: order.status, payAmount: order.payAmount, items: order.items?.length }).slice(0, 300));
assert(res.status === 200 || res.status === 201, 'create order failed: ' + JSON.stringify(order).slice(0, 400));

res = await fetch(GW + '/api/orders/counts', { headers: auth });
log('counts:', res.status, JSON.stringify(await res.json()));

// pay
res = await fetch(GW + '/api/orders/' + order.id + '/pay', { method: 'POST', headers: auth });
order = await res.json();
log('pay:', res.status, order.status, order.paidAt ? 'paidAt ok' : 'no paidAt');
assert(order.status === 'PENDING_SHIPMENT', 'pay failed: ' + JSON.stringify(order).slice(0, 300));

// ship (demo)
res = await fetch(GW + '/api/orders/' + order.id + '/ship', { method: 'POST', headers: auth });
order = await res.json();
log('ship:', res.status, order.status);
assert(order.status === 'PENDING_RECEIPT', 'ship failed: ' + JSON.stringify(order).slice(0, 300));

// confirm receipt
res = await fetch(GW + '/api/orders/' + order.id + '/confirm', { method: 'POST', headers: auth });
order = await res.json();
log('confirm:', res.status, order.status);
assert(order.status === 'COMPLETED', 'confirm failed: ' + JSON.stringify(order).slice(0, 300));

// second order: direct buy then cancel
res = await fetch(GW + '/api/orders', { method: 'POST', headers: { ...auth, 'Content-Type': 'application/json' }, body: JSON.stringify({ items: [{ productId: 2, skuId: 21, quantity: 1 }], addressId: addr.id }) });
let order2 = await res.json();
log('direct order create:', res.status, order2.id, order2.status);
assert(order2.id, 'direct order failed: ' + JSON.stringify(order2).slice(0, 300));
res = await fetch(GW + '/api/orders/' + order2.id + '/cancel', { method: 'POST', headers: auth });
order2 = await res.json();
log('cancel:', res.status, order2.status);
assert(order2.status === 'CANCELED', 'cancel failed: ' + JSON.stringify(order2).slice(0, 300));

// list orders
res = await fetch(GW + '/api/orders?page=1&size=10', { headers: auth });
const page = await res.json();
log('orders list:', res.status, 'total', page.total, 'items', page.items?.length, 'first status', page.items?.[0]?.status);

// cart now empty
res = await fetch(GW + '/api/cart', { headers: auth });
cart = await res.json();
log('cart after order:', res.status, 'items', cart.items.length);

// logout
if (tokens.id_token) {
  const logout = new URL(SSO + '/connect/logout');
  logout.search = new URLSearchParams({ id_token_hint: tokens.id_token, post_logout_redirect_uri: WEB + '/' }).toString();
  res = await jar.fetch(logout.toString());
  log('logout:', res.status, res.headers.get('location'));
} else {
  log('no id_token (skip logout)');
}

// invalid token rejected
res = await fetch(GW + '/api/cart', { headers: { Authorization: 'Bearer invalid' } });
log('invalid token cart status:', res.status);
assert(res.status === 401, 'invalid token should be 401');

log('E2E DONE');
