Pages.login = async () => {
  if (ME) { location.href = ME.role === "ADMIN" ? "admin.html" : ME.role === "FITNESS" ? "fitness.html" : "menu.html"; return; }
  $("#loginForm").onsubmit = async e => {
    e.preventDefault();
    $("#loginErr").textContent = "";
    try {
      const u = await api("/auth/login", "POST", { email: $("#email").value, password: $("#password").value });
      location.href = u.role === "ADMIN" ? "admin.html" : u.role === "FITNESS" ? "fitness.html" : "menu.html";
    } catch (err) { $("#loginErr").textContent = err.message; }
  };
};

Pages.register = async () => {
  if (ME) { location.href = "index.html"; return; }
  const show = type => {
    $("#regularForm").style.display = type === "regular" ? "block" : "none";
    $("#fitnessForm").style.display = type === "fitness" ? "block" : "none";
    $$(".tabs button").forEach(b => b.classList.toggle("on", b.dataset.type === type));
  };
  $$(".tabs button").forEach(b => b.onclick = () => show(b.dataset.type));
  show(new URLSearchParams(location.search).get("type") === "fitness" ? "fitness" : "regular");
  $("#fAllergies").innerHTML = ALLERGENS.map(a => `<label><input type="checkbox" value="${a}"> ${a}</label>`).join("");

  const common = p => ({
    fullName: $("#" + p + "Name").value, email: $("#" + p + "Email").value, phone: $("#" + p + "Phone").value,
    password: $("#" + p + "Pw").value, confirmPassword: $("#" + p + "Pw2").value, address: $("#" + p + "Address").value
  });
  const done = msg => { toast(msg); setTimeout(() => location.href = "login.html", 1200); };

  $("#regularForm").onsubmit = async e => {
    e.preventDefault(); $("#rErr").textContent = "";
    try { done((await api("/auth/register/regular", "POST", common("r"))).message); }
    catch (err) { $("#rErr").textContent = err.message; }
  };
  $("#fitnessForm").onsubmit = async e => {
    e.preventDefault(); $("#fErr").textContent = "";
    const body = {
      ...common("f"), age: parseInt($("#fAge").value) || null, heightCm: parseFloat($("#fHeight").value) || null,
      weightKg: parseFloat($("#fWeight").value) || null, gender: $("#fGender").value, activity: $("#fActivity").value,
      goal: $("#fGoal").value, preference: $("#fPref").value,
      allergies: $$("#fAllergies input:checked").map(x => x.value).join(",")
    };
    try { done((await api("/auth/register/fitness", "POST", body)).message); }
    catch (err) { $("#fErr").textContent = err.message; }
  };
};
