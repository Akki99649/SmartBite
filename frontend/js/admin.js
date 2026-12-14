// Admin dashboard. All calls hit /api/admin/** which the server restricts to ROLE_ADMIN.
function formModal(title, fields, init, onSave) {
  const bg = document.createElement("div"); bg.className = "modal-bg";
  const input = f => {
    const v = init[f.k] ?? (f.def ?? "");
    if (f.type === "select") return `<select id="f_${f.k}">${f.options.map(([val, lab]) => `<option value="${val}" ${String(val) === String(v) ? "selected" : ""}>${esc(lab)}</option>`).join("")}</select>`;
    if (f.type === "checkbox") return `<input type="checkbox" id="f_${f.k}" ${v === "" || v ? "checked" : ""} style="width:auto">`;
    return `<input id="f_${f.k}" type="${f.type || "text"}" step="any" value="${esc(v)}">`;
  };
  bg.innerHTML = `<div class="modal"><h2>${title}</h2><form>${fields.map(f => `<label>${f.label}</label>${input(f)}`).join("")}
    <p class="alert warn" id="fm_err" hidden></p><br><button class="btn" type="submit">Save</button> <button class="btn ghost" type="button" id="fm_close">Cancel</button></form></div>`;
  document.body.appendChild(bg);
  $("#fm_close").onclick = () => bg.remove();
  $("form", bg).onsubmit = async e => {
    e.preventDefault();
    const data = {};
    fields.forEach(f => {
      const el = $("#f_" + f.k);
      data[f.k] = f.type === "checkbox" ? el.checked : f.type === "number" || f.num ? (el.value === "" ? null : Number(el.value)) : el.value;
    });
    try { await onSave(data); bg.remove(); } catch (err) { $("#fm_err").textContent = err.message; $("#fm_err").hidden = false; }
  };
}

Pages.admin = async () => {
  if (!ME || ME.role !== "ADMIN") { $("#box").innerHTML = `<div class="empty"><h2>Admin only</h2>Please log in with the administrator account.<br><br><a class="btn" href="login.html">Login</a></div>`; return; }
  const tabs = ["Overview", "Restaurants", "Foods", "Orders", "Payments", "Users"];
  let cur = "Overview";
  const rest = { restaurants: [], cats: [] };

  const restFields = [{ k: "name", label: "Name" }, { k: "description", label: "Description" }, { k: "address", label: "Address" },
    { k: "cuisine", label: "Cuisine type" }, { k: "rating", label: "Rating (0-5)", type: "number" }, { k: "deliveryInfo", label: "Delivery information" },
    { k: "emoji", label: "Emoji image", def: "🍽️" }, { k: "available", label: "Available", type: "checkbox" }];
  const foodFields = () => [{ k: "name", label: "Name" },
    { k: "restaurantId", label: "Restaurant", type: "select", num: true, options: rest.restaurants.map(r => [r.id, r.name]) },
    { k: "categoryId", label: "Category", type: "select", num: true, options: rest.cats.map(c => [c.id, c.name]) },
    { k: "description", label: "Description" }, { k: "emoji", label: "Emoji image", def: "🍲" }, { k: "price", label: "Price (₹)", type: "number" },
    { k: "ingredients", label: "Ingredients (comma separated)" }, { k: "calories", label: "Calories", type: "number" },
    { k: "protein", label: "Protein (g)", type: "number" }, { k: "carbs", label: "Carbohydrates (g)", type: "number" }, { k: "fat", label: "Fat (g)", type: "number" },
    { k: "allergens", label: "Allergens (Milk, Peanuts, Tree nuts, Soy, Gluten, Eggs)" },
    { k: "foodType", label: "Food type", type: "select", options: [["VEG", "Vegetarian"], ["NON_VEG", "Non-vegetarian"], ["VEGAN", "Vegan"], ["EGG", "Egg"]] },
    { k: "available", label: "Available", type: "checkbox" }];

  const views = {
    async Overview() {
      const s = await api("/admin/stats");
      return `<div class="stats">
        <div class="stat"><small>Total users</small><div class="big">${s.totalUsers}</div></div>
        <div class="stat"><small>Regular users</small><div class="big">${s.regularUsers}</div></div>
        <div class="stat"><small>Fitness users</small><div class="big">${s.fitnessUsers}</div></div>
        <div class="stat"><small>Total orders</small><div class="big">${s.totalOrders}</div></div>
        <div class="stat"><small>Revenue (excl. cancelled)</small><div class="big">${money(s.revenue)}</div></div></div>
        <div class="two"><div><h3>Recent activity</h3><div class="tablewrap"><table class="data"><tr><th>Order</th><th>Customer</th><th>Total</th><th>Status</th></tr>
        ${s.recentActivity.map(o => `<tr><td>${esc(o.orderCode)}</td><td>${esc(o.customer)}</td><td>${money(o.total)}</td><td><span class="status ${o.status}">${STATUS_LABEL[o.status]}</span></td></tr>`).join("")}</table></div></div>
        <div><h3>Top foods</h3>${s.topFoods.map(f => `<div class="line" style="display:flex;justify-content:space-between"><span>${esc(f.name)}</span><b>${f.quantity}</b></div>`).join("") || "<small>No sales yet</small>"}
        <h3>Orders by status</h3>${Object.entries(s.ordersByStatus).map(([k, v]) => `<div class="line" style="display:flex;justify-content:space-between"><span>${STATUS_LABEL[k]}</span><b>${v}</b></div>`).join("") || "<small>No orders yet</small>"}</div></div>`;
    },
    async Restaurants() {
      const list = await api("/restaurants");
      return `<button class="btn" id="addRest">+ Add restaurant</button><br><br><div class="tablewrap"><table class="data"><tr><th>ID</th><th>Name</th><th>Cuisine</th><th>Rating</th><th>Open</th><th></th></tr>
        ${list.map(r => `<tr><td>${r.id}</td><td>${r.emoji} ${esc(r.name)}</td><td>${esc(r.cuisine)}</td><td>${r.rating}</td><td>${r.available ? "Yes" : "No"}</td>
        <td><button class="btn small" data-edit="${r.id}">Edit</button> <button class="btn danger small" data-del="${r.id}">Delete</button></td></tr>`).join("")}</table></div>`;
    },
    async Foods() {
      const list = await api("/foods");
      return `<button class="btn" id="addFood">+ Add food</button> <button class="btn green" id="addCat">+ Add category</button><br><br><div class="tablewrap"><table class="data"><tr><th>ID</th><th>Food</th><th>Restaurant</th><th>Category</th><th>Price</th><th>kcal</th><th>Avail.</th><th></th></tr>
        ${list.map(f => `<tr><td>${f.id}</td><td>${f.emoji} ${esc(f.name)}</td><td>${esc(f.restaurant.name)}</td><td>${esc(f.category.name)}</td><td>${money(f.price)}</td><td>${f.calories}</td><td>${f.available ? "Yes" : "No"}</td>
        <td><button class="btn small" data-edit="${f.id}">Edit</button> <button class="btn danger small" data-del="${f.id}">Delete</button></td></tr>`).join("")}</table></div>`;
    },
    async Orders() {
      const list = await api("/admin/orders");
      const opts = Object.entries(STATUS_LABEL);
      return `<div class="tablewrap"><table class="data"><tr><th>Order</th><th>Customer</th><th>Items</th><th>Total</th><th>Payment</th><th>Status</th></tr>
        ${list.map(o => `<tr><td>${esc(o.orderCode)}<br><small>${new Date(o.createdAt).toLocaleString()}</small></td><td>${esc(o.customer)}</td>
        <td>${o.items.map(i => i.quantity + "× " + esc(i.name)).join("<br>")}</td><td>${money(o.total)}</td><td>${esc(o.paymentMethod)}<br><small>${esc(o.paymentStatus)}</small></td>
        <td><select data-status="${o.id}">${opts.map(([k, v]) => `<option value="${k}" ${k === o.status ? "selected" : ""}>${v}</option>`).join("")}</select></td></tr>`).join("")}</table></div>`;
    },
    async Payments() {
      const list = await api("/admin/payments");
      return `<div class="alert info">ONLINE_TEST payments are simulated. No card data is stored.</div><div class="tablewrap"><table class="data"><tr><th>ID</th><th>Order</th><th>Amount</th><th>Method</th><th>Transaction ref</th><th>Status</th><th>Date</th></tr>
        ${list.map(p => `<tr><td>${p.id}</td><td>${esc(p.orderCode)}</td><td>${money(p.amount)}</td><td>${esc(p.method)}</td><td>${esc(p.transactionRef)}</td><td>${esc(p.status)}</td><td>${new Date(p.paidAt).toLocaleString()}</td></tr>`).join("")}</table></div>`;
    },
    async Users() {
      const list = await api("/admin/users");
      return `<div class="tablewrap"><table class="data"><tr><th>ID</th><th>Name</th><th>Email</th><th>Phone</th><th>Role</th><th>Joined</th></tr>
        ${list.map(u => `<tr><td>${u.id}</td><td>${esc(u.fullName)}</td><td>${esc(u.email)}</td><td>${esc(u.phone)}</td><td>${u.role}</td><td>${new Date(u.createdAt).toLocaleDateString()}</td></tr>`).join("")}</table></div>`;
    }
  };

  const wire = async () => {
    const save = (method, path) => async data => { await api(path, method, data); toast("Saved"); show(cur); };
    const del = path => async id => { if (!confirm("Delete this item?")) return; try { await api(path + id, "DELETE"); toast("Deleted"); show(cur); } catch (e) { fail(e); } };
    if (cur === "Restaurants") {
      const list = await api("/restaurants");
      $("#addRest").onclick = () => formModal("Add restaurant", restFields, {}, save("POST", "/admin/restaurants"));
      $$("[data-edit]").forEach(b => b.onclick = () => { const r = list.find(x => x.id == b.dataset.edit); formModal("Edit restaurant", restFields, r, save("PUT", "/admin/restaurants/" + r.id)); });
      $$("[data-del]").forEach(b => b.onclick = () => del("/admin/restaurants/")(b.dataset.del));
    }
    if (cur === "Foods") {
      const list = await api("/foods");
      const flat = f => ({ ...f, restaurantId: f.restaurant.id, categoryId: f.category.id });
      $("#addFood").onclick = () => formModal("Add food", foodFields(), {}, save("POST", "/admin/foods"));
      $("#addCat").onclick = () => formModal("Add category", [{ k: "name", label: "Category name" }, { k: "emoji", label: "Emoji", def: "🍴" }], {}, async d => { await api("/admin/categories", "POST", d); toast("Category added"); await refs(); });
      $$("[data-edit]").forEach(b => b.onclick = () => { const f = list.find(x => x.id == b.dataset.edit); formModal("Edit food", foodFields(), flat(f), save("PUT", "/admin/foods/" + f.id)); });
      $$("[data-del]").forEach(b => b.onclick = () => del("/admin/foods/")(b.dataset.del));
    }
    if (cur === "Orders") $$("[data-status]").forEach(s => s.onchange = async () => {
      try { await api(`/admin/orders/${s.dataset.status}/status`, "PUT", { status: s.value }); toast("Status updated"); } catch (e) { fail(e); show(cur); }
    });
  };
  const refs = async () => { [rest.restaurants, rest.cats] = await Promise.all([api("/restaurants"), api("/categories")]); };
  const show = async name => {
    cur = name;
    $$(".tabs button").forEach(b => b.classList.toggle("on", b.textContent === name));
    await refs();
    $("#view").innerHTML = await views[name]();
    await wire();
  };
  $("#box").innerHTML = `<h1>Admin dashboard</h1><div class="tabs">${tabs.map(t => `<button>${t}</button>`).join("")}</div><div id="view"></div>`;
  $$(".tabs button").forEach(b => b.onclick = () => show(b.textContent).catch(fail));
  show("Overview").catch(fail);
};
