// Shared helpers + page router. Page scripts register themselves on window.Pages.
window.Pages = {};
let ME = null;
const ALLERGENS = ["Milk", "Peanuts", "Tree nuts", "Soy", "Gluten", "Eggs"];
const money = n => "₹" + (Math.round(n * 100) / 100).toFixed(2).replace(/\.00$/, "");
const esc = s => String(s ?? "").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];

function toast(msg, isErr) {
  const t = document.createElement("div");
  t.className = "toast" + (isErr ? " err" : "");
  t.textContent = msg;
  document.body.appendChild(t);
  setTimeout(() => t.remove(), 3000);
}
const fail = e => toast(e.message, true);

async function loadMe() {
  try { ME = await api("/auth/me"); } catch (e) { ME = null; }
  return ME;
}

function localAllergies() { try { return JSON.parse(localStorage.getItem("sb_allergies") || "[]"); } catch (e) { return []; } }
function myAllergies() {
  const fromProfile = ME && ME.allergies ? ME.allergies.split(",").map(s => s.trim()).filter(Boolean) : [];
  return [...new Set([...fromProfile, ...localAllergies()])];
}
function allergenHits(food) {
  const mine = myAllergies().map(a => a.toLowerCase());
  return (food.allergens || "").split(",").map(s => s.trim()).filter(a => a && mine.includes(a.toLowerCase()));
}

function renderNav() {
  const page = document.body.dataset.page;
  const link = (href, label, key) => `<a href="${href}" class="${page === key ? "active" : ""}">${label}</a>`;
  let h = `<a class="logo" href="index.html">Smart<span>Bite</span></a><div class="links">` +
    link("index.html", "Home", "home") + link("restaurants.html", "Restaurants", "restaurants") +
    link("menu.html", "Food Menu", "menu") + link("index.html#about", "About Us", "about") +
    link("fitness.html", "Fitness", "fitness");
  if (ME && ME.role !== "ADMIN") h += link("cart.html", `Cart <span id="cartCount"></span>`, "cart") + link("orders.html", "Orders", "orders");
  if (ME && ME.role === "ADMIN") h += link("admin.html", "Admin", "admin");
  if (ME) h += `<a href="#" id="logoutBtn">Logout (${esc(ME.fullName.split(" ")[0])})</a>`;
  else h += link("login.html", "Login", "login") + link("register.html", "Register", "register");
  $("#nav").innerHTML = h + "</div>";
  $("#nav").className = "top";
  const lo = $("#logoutBtn");
  if (lo) lo.onclick = async e => { e.preventDefault(); await api("/auth/logout", "POST"); location.href = "index.html"; };
  $("#footer").innerHTML = `<b>SmartBite</b> - Eat Smart. Stay Fit. Live Better.<br><small>Calorie and nutrition values are estimates, not medical advice.</small>`;
}

async function updateCartCount() {
  if (!ME || ME.role === "ADMIN") return;
  try {
    const c = await api("/cart");
    const n = c.items.reduce((s, i) => s + i.quantity, 0);
    const el = $("#cartCount"); if (el && n) el.textContent = "(" + n + ")";
  } catch (e) {}
}

function requireLogin() {
  if (!ME) { location.href = "login.html"; return false; }
  return true;
}

// ----- food card + detail modal (used on several pages) -----
function foodCard(f) {
  const hits = allergenHits(f);
  return `<div class="card">
    <div class="thumb">${f.emoji}</div>
    <h3 style="margin:0">${esc(f.name)}</h3>
    <small>${esc(f.restaurant.name)} · ${esc(f.category.name)}</small><br>
    <span class="tag ${f.foodType === "NON_VEG" ? "warn" : "ok"}">${f.foodType.replace("_", "-")}</span>
    ${hits.length ? `<span class="tag warn">⚠ Contains ${esc(hits.join(", "))}</span>` : ""}
    ${f.available && f.restaurant.available ? "" : `<span class="tag warn">Unavailable</span>`}
    <div class="nutri"><span><b>${f.calories}</b> kcal</span><span>P <b>${f.protein}g</b></span><span>C <b>${f.carbs}g</b></span><span>F <b>${f.fat}g</b></span></div>
    <div style="display:flex;justify-content:space-between;align-items:center">
      <span class="price">${money(f.price)}</span>
      <button class="btn small" onclick="openFood(${f.id})">View & Add</button></div></div>`;
}

async function openFood(id) {
  try {
    const f = await api("/foods/" + id);
    const hits = allergenHits(f);
    const bg = document.createElement("div");
    bg.className = "modal-bg";
    const canBuy = f.available && f.restaurant.available;
    bg.innerHTML = `<div class="modal"><div class="thumb">${f.emoji}</div><h2>${esc(f.name)}</h2>
      <p>${esc(f.description)}</p><p><b>Restaurant:</b> ${esc(f.restaurant.name)}</p>
      ${hits.length ? `<div class="alert warn">⚠ Allergy warning: contains <b>${esc(hits.join(", "))}</b>.</div>` : ""}
      <h3>Nutrition (per serving)</h3>
      <div class="stats" style="grid-template-columns:repeat(4,1fr)">
        <div class="stat"><small>Calories</small><div class="big">${f.calories}</div></div>
        <div class="stat"><small>Protein</small><div class="big">${f.protein}g</div></div>
        <div class="stat"><small>Carbs</small><div class="big">${f.carbs}g</div></div>
        <div class="stat"><small>Fat</small><div class="big">${f.fat}g</div></div></div>
      <p><b>Ingredients:</b> ${esc(f.ingredients)}</p>
      <p><b>Allergens listed:</b> ${esc(f.allergens) || "none listed"}<br>
      <small>Always check with the restaurant about cross-contamination. We cannot guarantee any dish is allergy-safe.</small></p>
      <div style="display:flex;gap:10px;align-items:center;justify-content:space-between;margin-top:14px">
        <span class="price">${money(f.price)}</span>
        <span><button class="btn ghost small" id="mClose">Close</button>
        <button class="btn small" id="mAdd" ${canBuy ? "" : "disabled"}>Add to cart</button></span></div></div>`;
    document.body.appendChild(bg);
    $("#mClose").onclick = () => bg.remove();
    bg.onclick = e => { if (e.target === bg) bg.remove(); };
    $("#mAdd").onclick = async () => {
      if (!ME) { location.href = "login.html"; return; }
      if (ME.role === "ADMIN") return toast("Admins cannot place orders", true);
      try { await api("/cart", "POST", { foodId: f.id, quantity: 1 }); toast(f.name + " added to cart"); bg.remove(); updateCartCount(); }
      catch (e) { fail(e); }
    };
  } catch (e) { fail(e); }
}

function restaurantCard(r) {
  return `<div class="card"><div class="thumb">${r.emoji}</div><h3 style="margin:0">${esc(r.name)}</h3>
    <span class="tag">${esc(r.cuisine)}</span><span class="tag">⭐ ${r.rating}</span>
    <span class="tag ${r.available ? "ok" : "warn"}">${r.available ? "Open" : "Closed"}</span>
    <p style="margin:6px 0">${esc(r.description)}</p><small>📍 ${esc(r.address)}<br>🛵 ${esc(r.deliveryInfo)}</small><br><br>
    <a class="btn small" href="menu.html?restaurantId=${r.id}">View menu</a></div>`;
}

// ----- pages -----
Pages.home = async () => {
  const [rs, fs] = await Promise.all([api("/restaurants"), api("/foods")]);
  $("#featured").innerHTML = rs.slice(0, 3).map(restaurantCard).join("");
  $("#popular").innerHTML = fs.slice(0, 6).map(foodCard).join("");
  $("#healthy").innerHTML = fs.filter(f => f.calories <= 450 && f.protein >= 12).slice(0, 6).map(foodCard).join("");
};

Pages.restaurants = async () => {
  const cuisines = [...new Set((await api("/restaurants")).map(r => r.cuisine))];
  $("#cuisine").innerHTML = `<option value="">All cuisines</option>` + cuisines.map(c => `<option>${esc(c)}</option>`).join("");
  const load = async () => {
    const list = await api(`/restaurants?q=${encodeURIComponent($("#q").value)}&cuisine=${encodeURIComponent($("#cuisine").value)}`);
    $("#list").innerHTML = list.length ? list.map(restaurantCard).join("") : `<div class="empty">No restaurants found</div>`;
  };
  $("#q").oninput = load; $("#cuisine").onchange = load; load();
};

Pages.menu = async () => {
  const params = new URLSearchParams(location.search);
  const [cats, rs] = await Promise.all([api("/categories"), api("/restaurants")]);
  $("#cat").innerHTML = `<option value="">All categories</option>` + cats.map(c => `<option value="${c.id}">${c.emoji} ${esc(c.name)}</option>`).join("");
  $("#rest").innerHTML = `<option value="">All restaurants</option>` + rs.map(r => `<option value="${r.id}">${esc(r.name)}</option>`).join("");
  if (params.get("restaurantId")) $("#rest").value = params.get("restaurantId");
  if (params.get("type")) $("#type").value = params.get("type");
  $("#allergyBox").innerHTML = ALLERGENS.map(a => `<label><input type="checkbox" value="${a}" ${localAllergies().includes(a) ? "checked" : ""}> ${a}</label>`).join("");
  const load = async () => {
    const qs = new URLSearchParams({ q: $("#q").value, categoryId: $("#cat").value, restaurantId: $("#rest").value, type: $("#type").value });
    const list = await api("/foods?" + qs);
    $("#list").innerHTML = list.length ? list.map(foodCard).join("") : `<div class="empty">No food found</div>`;
  };
  ["#q"].forEach(s => $(s).oninput = load);
  ["#cat", "#rest", "#type"].forEach(s => $(s).onchange = load);
  $$("#allergyBox input").forEach(cb => cb.onchange = () => {
    localStorage.setItem("sb_allergies", JSON.stringify($$("#allergyBox input:checked").map(x => x.value)));
    load();
  });
  load();
  // ingredient explorer
  $("#ingQ").oninput = async () => {
    const q = $("#ingQ").value.trim();
    if (!q) { $("#ingList").innerHTML = ""; return; }
    const list = await api("/ingredients?q=" + encodeURIComponent(q));
    $("#ingList").innerHTML = list.length ? list.map(i => `<div class="card" style="margin:6px 0"><b>${esc(i.name)}</b><br><small>Found in: ${esc(i.foods.join(", "))}</small></div>`).join("") : `<div class="empty">No ingredient found</div>`;
  };
};

document.addEventListener("DOMContentLoaded", async () => {
  await loadMe();
  renderNav();
  updateCartCount();
  const fn = Pages[document.body.dataset.page];
  if (fn) { try { await fn(); } catch (e) { fail(e); } }
});
