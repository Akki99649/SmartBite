const GOAL_LABEL = { weight_loss: "Weight loss", weight_gain: "Weight gain", muscle_building: "Muscle building", maintenance: "Weight maintenance", general_fitness: "General fitness" };
const ACT_LABEL = { sedentary: "Sedentary", light: "Lightly active", moderate: "Moderately active", active: "Very active", very_active: "Extra active" };
const PREF_LABEL = { vegetarian: "Vegetarian", non_vegetarian: "Non-vegetarian", vegan: "Vegan", eggetarian: "Eggetarian" };
const DISCLAIMER = "Calorie and nutrition targets are estimates and not a medical prescription. Consult a doctor or dietitian for personal advice.";

function needFitness(boxId) {
  if (!ME) { $(boxId).innerHTML = `<div class="empty"><h2>Fitness tracking</h2>Log in with a Fitness account to use this feature.<br><br><a class="btn" href="login.html">Login</a> <a class="btn ghost" href="register.html?type=fitness">Join as Fitness user</a></div>`; return false; }
  if (ME.role !== "FITNESS") { $(boxId).innerHTML = `<div class="empty"><h2>Fitness tracking</h2>${ME.role === "ADMIN" ? "Admins do not have fitness profiles." : "Your account is a regular account. Fitness tracking needs a Fitness account - register one with a different email."}<br><br>${ME.role === "ADMIN" ? "" : `<a class="btn" href="register.html?type=fitness">Create Fitness account</a>`}</div>`; return false; }
  return true;
}

function bars(daily) {
  const rows = [["Calories", "calories", "kcal"], ["Protein", "protein", "g"], ["Carbohydrates", "carbs", "g"], ["Fat", "fat", "g"]];
  return rows.map(([label, k, u]) => {
    const c = daily.consumed[k], t = daily.targets[k], pct = t ? Math.min(100, Math.round(100 * c / t)) : 0;
    return `<b>${label}</b> <small>${c} / ${t} ${u} (${daily.remaining[k] >= 0 ? daily.remaining[k] + " left" : -daily.remaining[k] + " over"})</small>
      <div class="bar ${c > t ? "over" : ""}"><i style="width:${pct}%"></i></div>`;
  }).join("");
}

function chart(p) {
  const target = p.targets.calories || 1;
  const max = Math.max(target, ...p.days.map(d => d.calories), 1);
  return `<div class="chart">${p.days.map(d => `<div class="col" title="${d.date}: ${d.calories} kcal, P${d.protein} C${d.carbs} F${d.fat}">
    <i style="height:${Math.round(100 * d.calories / max)}%"></i><span>${d.date.slice(5)}</span></div>`).join("")}</div>
    <small>Average: <b>${p.average.calories}</b> kcal · P ${p.average.protein}g · C ${p.average.carbs}g · F ${p.average.fat}g per day. Daily target: ${target} kcal.</small>`;
}

async function drawProgress() {
  const [w, m] = await Promise.all([api("/fitness/progress?days=7"), api("/fitness/progress?days=30")]);
  $("#weekly").innerHTML = chart(w); $("#monthly").innerHTML = chart(m);
}

function historyTable(list, onChange) {
  if (!list.length) return `<div class="empty">Nothing logged yet.</div>`;
  return `<div class="tablewrap"><table class="data"><tr><th>When</th><th>Food</th><th>Qty</th><th>kcal</th><th>P</th><th>C</th><th>F</th><th></th></tr>
    ${list.map(h => `<tr><td>${new Date(h.time).toLocaleString()}</td><td>${esc(h.foodName)}</td><td>${h.quantity}</td><td>${h.calories}</td><td>${h.protein}</td><td>${h.carbs}</td><td>${h.fat}</td>
    <td><button class="btn danger small" data-del="${h.id}">Remove</button></td></tr>`).join("")}</table></div>`;
}
function bindDelete(root, after) {
  $$("[data-del]", root).forEach(b => b.onclick = async () => {
    if (!confirm("Remove this entry from your nutrition history?")) return;
    try { await api("/fitness/history/" + b.dataset.del, "DELETE"); toast("Entry removed"); after(); } catch (e) { fail(e); }
  });
}

Pages.fitness = async () => {
  if (!needFitness("#box")) return;
  const draw = async () => {
    const d = await api("/fitness/dashboard"), p = d.profile, t = d.targets;
    $("#box").innerHTML = `<h1>Welcome back, ${esc(d.name.split(" ")[0])} 💪</h1>
      <div class="alert info">${DISCLAIMER}</div>
      <div class="stats">
        <div class="stat"><small>Height</small><div class="big">${p.heightCm} cm</div></div>
        <div class="stat"><small>Weight</small><div class="big">${p.weightKg} kg</div></div>
        <div class="stat"><small>Goal</small><div class="big" style="font-size:1.1rem">${GOAL_LABEL[p.goal]}</div></div>
        <div class="stat"><small>Activity</small><div class="big" style="font-size:1.1rem">${ACT_LABEL[p.activity]}</div></div>
        <div class="stat"><small>Daily calorie target</small><div class="big">${t.calories} kcal</div></div>
        <div class="stat"><small>Consumed / Remaining</small><div class="big" style="font-size:1.2rem">${d.daily.consumed.calories} / ${d.daily.remaining.calories}</div></div></div>
      <div class="two"><div class="summary"><h3>Today's progress</h3>${bars(d.daily)}
        <small>Estimated BMR ${t.bmr} kcal · TDEE ${t.tdee} kcal</small></div>
        <div class="summary"><h3>Eaten today</h3>${d.today.length ? d.today.map(e => `<div class="line" style="display:flex;justify-content:space-between"><span>${esc(e.foodName)}</span><span>${e.calories} kcal</span></div>`).join("") : "<small>Nothing logged. Use <b>Mark as Eaten</b> on the Nutrition page after you eat.</small>"}
        <br><a class="btn small" href="nutrition.html">Open nutrition tracker</a></div></div>
      <h2>Weekly progress</h2><div id="weekly"></div><h2>Monthly progress</h2><div id="monthly"></div>
      <h2>Recommended meals for you</h2><div class="grid" id="recs"></div>
      <h2>Fitness profile & targets</h2><div class="formbox" style="max-width:none"><form id="profForm">
        <div class="row2"><div><label>Age</label><input id="pAge" type="number" value="${p.age}"></div>
        <div><label>Height (cm)</label><input id="pH" type="number" step="0.1" value="${p.heightCm}"></div>
        <div><label>Weight (kg)</label><input id="pW" type="number" step="0.1" value="${p.weightKg}"></div>
        <div><label>Gender (optional)</label><select id="pG"><option value="">Prefer not to say</option><option value="male">Male</option><option value="female">Female</option><option value="other">Other</option></select></div>
        <div><label>Activity level</label><select id="pAct">${Object.entries(ACT_LABEL).map(([k, v]) => `<option value="${k}">${v}</option>`).join("")}</select></div>
        <div><label>Fitness goal</label><select id="pGoal">${Object.entries(GOAL_LABEL).map(([k, v]) => `<option value="${k}">${v}</option>`).join("")}</select></div>
        <div><label>Food preference</label><select id="pPref">${Object.entries(PREF_LABEL).map(([k, v]) => `<option value="${k}">${v}</option>`).join("")}</select></div></div>
        <label>Allergies</label><div class="checks" id="pAll">${ALLERGENS.map(a => `<label><input type="checkbox" value="${a}" ${(p.allergies || "").split(",").includes(a) ? "checked" : ""}> ${a}</label>`).join("")}</div>
        <h3>Adjust targets (leave blank to use the automatic estimate)</h3>
        <div class="row2"><div><label>Calories (kcal)</label><input id="tCal" type="number" placeholder="auto: ${t.calories}" value="${p.calorieTarget ?? ""}"></div>
        <div><label>Protein (g)</label><input id="tPro" type="number" value="${p.proteinTarget ?? ""}"></div>
        <div><label>Carbs (g)</label><input id="tCarb" type="number" value="${p.carbTarget ?? ""}"></div>
        <div><label>Fat (g)</label><input id="tFat" type="number" value="${p.fatTarget ?? ""}"></div></div>
        <p class="alert warn" style="margin-top:10px" id="pErr" hidden></p>
        <button class="btn" type="submit">Save profile</button></form></div>`;
    $("#pG").value = p.gender || ""; $("#pAct").value = p.activity; $("#pGoal").value = p.goal; $("#pPref").value = p.preference;
    const num = id => $(id).value === "" ? null : Number($(id).value);
    $("#profForm").onsubmit = async e => {
      e.preventDefault(); $("#pErr").hidden = true;
      try {
        await api("/fitness/profile", "PUT", { age: num("#pAge"), heightCm: num("#pH"), weightKg: num("#pW"), gender: $("#pG").value,
          activity: $("#pAct").value, goal: $("#pGoal").value, preference: $("#pPref").value,
          allergies: $$("#pAll input:checked").map(x => x.value).join(","),
          calorieTarget: num("#tCal"), proteinTarget: num("#tPro"), carbTarget: num("#tCarb"), fatTarget: num("#tFat") });
        toast("Profile saved"); await loadMe(); draw();
      } catch (err) { $("#pErr").textContent = err.message; $("#pErr").hidden = false; }
    };
    drawProgress().catch(fail);
    api("/fitness/recommendations").then(r => {
      $("#recs").innerHTML = r.length ? r.map(f => `<div class="card"><div class="thumb">${f.emoji}</div><h3 style="margin:0">${esc(f.name)}</h3>
        <small>${esc(f.restaurant)}</small><div class="nutri"><span><b>${f.calories}</b> kcal</span><span>P <b>${f.protein}g</b></span><span>C <b>${f.carbs}g</b></span><span>F <b>${f.fat}g</b></span></div>
        <small>${esc(f.reason)}</small><div style="display:flex;justify-content:space-between;align-items:center;margin-top:8px"><span class="price">${money(f.price)}</span>
        <button class="btn small" data-add="${f.id}">Add to cart</button></div></div>`).join("") : `<div class="empty">No matching meals for your preferences and allergies.</div>`;
      $$("[data-add]").forEach(b => b.onclick = async () => { try { await api("/cart", "POST", { foodId: +b.dataset.add, quantity: 1 }); toast("Added to cart"); updateCartCount(); } catch (e) { fail(e); } });
    }).catch(fail);
  };
  draw();
};

Pages.nutrition = async () => {
  if (!needFitness("#box")) return;
  $("#box").innerHTML = `<h1>Nutrition tracker</h1><div class="alert info">Ordering food does not count as eating it. Tap <b>Mark as Eaten</b> once you have actually eaten.</div>
    <h2>Ordered, not yet eaten</h2><div id="uneaten"></div><h2>Today</h2><div class="summary" id="today"></div>
    <h2>Consumption history (30 days)</h2><div id="hist"></div><h2>Weekly progress</h2><div id="weekly"></div><h2>Monthly progress</h2><div id="monthly"></div>`;
  const draw = async () => {
    const [un, d, h] = await Promise.all([api("/fitness/uneaten"), api("/fitness/dashboard"), api("/fitness/history?days=30")]);
    $("#uneaten").innerHTML = un.length ? `<div class="tablewrap"><table class="data"><tr><th>Order</th><th>Food</th><th>Qty</th><th>kcal</th><th>Protein</th><th>Status</th><th></th></tr>${un.map(x => `<tr><td>${esc(x.orderCode)}</td><td>${esc(x.name)}</td><td>${x.quantity}</td><td>${x.calories}</td><td>${x.protein}g</td><td>${STATUS_LABEL[x.status]}</td>
      <td><button class="btn green small" data-eat="${x.orderItemId}">Mark as Eaten</button></td></tr>`).join("")}</table></div>` : `<div class="empty">Nothing waiting. <a href="menu.html">Order some food</a></div>`;
    $$("[data-eat]").forEach(b => b.onclick = async () => {
      b.disabled = true;
      try { toast((await api("/fitness/eaten/" + b.dataset.eat, "POST")).message); } catch (e) { toast(e.message, true); }
      draw();
    });
    $("#today").innerHTML = bars(d.daily);
    $("#hist").innerHTML = historyTable(h); bindDelete($("#hist"), draw);
    drawProgress().catch(fail);
  };
  draw();
};
