const STATUS_LABEL = { PLACED: "Placed", CONFIRMED: "Confirmed", PREPARING: "Preparing", OUT_FOR_DELIVERY: "Out for delivery", DELIVERED: "Delivered", CANCELLED: "Cancelled" };
const couponCode = () => sessionStorage.getItem("sb_coupon") || "";

function summaryHtml(p) {
  return `<div class="line"><span>Subtotal</span><span>${money(p.subtotal)}</span></div>
    <div class="line"><span>Delivery</span><span>${p.delivery ? money(p.delivery) : "Free"}</span></div>
    ${p.discount ? `<div class="line"><span>Discount (${esc(p.couponCode)})</span><span>- ${money(p.discount)}</span></div>` : ""}
    <div class="line total"><span>Total</span><span>${money(p.total)}</span></div>`;
}

Pages.cart = async () => {
  if (!requireLogin()) return;
  if (ME.role === "ADMIN") { $("#cartBox").innerHTML = `<div class="empty">Admins do not have a cart.</div>`; return; }
  const draw = async () => {
    const c = await api("/cart?coupon=" + encodeURIComponent(couponCode()));
    if (!c.items.length) {
      $("#cartBox").innerHTML = `<div class="empty">Your cart is empty.<br><br><a class="btn" href="menu.html">Browse food</a></div>`; return;
    }
    $("#cartBox").innerHTML = `<div class="two"><div>${c.items.map(i => `
      <div class="cartrow"><div class="thumb" style="width:70px;height:70px;font-size:2rem;margin:0">${i.emoji}</div>
        <div class="grow"><b>${esc(i.name)}</b><br><small>${esc(i.restaurant)} · ${i.calories} kcal</small>
          ${i.available ? "" : `<br><span class="tag warn">No longer available - remove it</span>`}</div>
        <div class="qty"><button data-id="${i.foodId}" data-q="${i.quantity - 1}">−</button><b>${i.quantity}</b>
          <button data-id="${i.foodId}" data-q="${i.quantity + 1}">+</button></div>
        <b>${money(i.lineTotal)}</b>
        <button class="btn danger small" data-rm="${i.foodId}">Remove</button></div>`).join("")}</div>
      <div class="summary"><h3>Order summary</h3><div id="sum">${summaryHtml(c.pricing)}</div>
        <label>Coupon code</label><div style="display:flex;gap:8px"><input id="coupon" value="${esc(couponCode())}" placeholder="SMART10 or FIT50">
        <button class="btn small green" id="applyCoupon">Apply</button></div>
        <small id="cmsg">${esc(c.pricing.couponMessage || "")}</small><br><br>
        <a class="btn" href="checkout.html" style="width:100%;text-align:center">Proceed to checkout</a></div></div>`;
    $$("[data-q]").forEach(b => b.onclick = async () => { try { await api("/cart/" + b.dataset.id, "PUT", { quantity: +b.dataset.q }); await draw(); updateCartCount(); } catch (e) { fail(e); } });
    $$("[data-rm]").forEach(b => b.onclick = async () => { try { await api("/cart/" + b.dataset.rm, "DELETE"); await draw(); updateCartCount(); } catch (e) { fail(e); } });
    $("#applyCoupon").onclick = () => { sessionStorage.setItem("sb_coupon", $("#coupon").value.trim()); draw(); };
  };
  await draw();
};

Pages.checkout = async () => {
  if (!requireLogin()) return;
  const c = await api("/cart?coupon=" + encodeURIComponent(couponCode()));
  if (!c.items.length) { location.href = "cart.html"; return; }
  $("#items").innerHTML = c.items.map(i => `<div class="line"><span>${i.quantity} × ${esc(i.name)}</span><span>${money(i.lineTotal)}</span></div>`).join("");
  $("#sum").innerHTML = summaryHtml(c.pricing);
  $("#address").value = ME.address || "";
  $("#placeBtn").onclick = async () => {
    $("#placeBtn").disabled = true;               // prevents double submission
    try {
      const o = await api("/orders", "POST", {
        address: $("#address").value, paymentMethod: $("input[name=pay]:checked").value, coupon: couponCode()
      });
      sessionStorage.removeItem("sb_coupon");
      location.href = "orders.html?new=" + o.orderCode;
    } catch (e) { fail(e); $("#placeBtn").disabled = false; }
  };
};

Pages.orders = async () => {
  if (!requireLogin()) return;
  const isFit = ME.role === "FITNESS";
  const newCode = new URLSearchParams(location.search).get("new");
  if (newCode) $("#flash").innerHTML = `<div class="alert info">🎉 Order <b>${esc(newCode)}</b> placed successfully!</div>`;
  const draw = async () => {
    const list = await api("/orders");
    if (!list.length) { $("#list").innerHTML = `<div class="empty">No orders yet.<br><br><a class="btn" href="menu.html">Order something</a></div>`; return; }
    $("#list").innerHTML = list.map(o => `<div class="card" style="margin-bottom:16px">
      <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px"><b>${esc(o.orderCode)}</b>
        <span class="status ${o.status}">${STATUS_LABEL[o.status]}</span></div>
      <small>${new Date(o.createdAt).toLocaleString()} · ${esc(o.paymentMethod === "COD" ? "Cash on delivery" : "Online (TEST payment)")} · Payment: ${esc(o.paymentStatus)}</small>
      <div style="margin:8px 0">${o.items.map(i => `<div class="line" style="display:flex;justify-content:space-between;gap:8px;padding:3px 0">
        <span>${i.quantity} × ${esc(i.name)}</span>
        <span>${isFit && o.status !== "CANCELLED" ? `<button class="btn small green" data-eat="${i.id}">Mark as Eaten</button>` : ""} ${money(i.price * i.quantity)}</span></div>`).join("")}</div>
      <small>📍 ${esc(o.deliveryAddress)}</small>
      <div style="display:flex;justify-content:space-between;align-items:center;margin-top:8px">
        <b>Total ${money(o.total)}</b>
        ${["PLACED", "CONFIRMED"].includes(o.status) ? `<button class="btn danger small" data-cancel="${o.id}">Cancel order</button>` : ""}</div></div>`).join("");
    $$("[data-cancel]").forEach(b => b.onclick = async () => {
      if (!confirm("Cancel this order?")) return;
      try { await api(`/orders/${b.dataset.cancel}/cancel`, "POST"); toast("Order cancelled"); draw(); } catch (e) { fail(e); }
    });
    $$("[data-eat]").forEach(b => b.onclick = async () => {
      b.disabled = true;                          // stops accidental repeated clicks; server also rejects duplicates
      try { toast((await api("/fitness/eaten/" + b.dataset.eat, "POST")).message); b.textContent = "Eaten ✓"; }
      catch (e) { toast(e.message, true); if (e.status === 409) b.textContent = "Eaten ✓"; else b.disabled = false; }
    });
  };
  draw();
};
