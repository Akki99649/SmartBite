"""Rule-based food recommender. score() is the single place to swap in an ML model later."""

PREF_ALLOWED = {
    "vegetarian": {"VEG", "VEGAN"},
    "vegan": {"VEGAN"},
    "eggetarian": {"VEG", "VEGAN", "EGG"},
    "non_vegetarian": {"VEG", "VEGAN", "EGG", "NON_VEG"},
}


def _allergens(food):
    return {a.strip().lower() for a in (food.get("allergens") or "").split(",") if a.strip()}


def eligible(food, preference, allergies):
    allowed = PREF_ALLOWED.get((preference or "non_vegetarian").lower(), PREF_ALLOWED["non_vegetarian"])
    if food.get("foodType") not in allowed:
        return False
    user_all = {a.strip().lower() for a in (allergies or "").split(",") if a.strip()}
    return not (_allergens(food) & user_all)


def score(food, goal, remaining_cal, remaining_protein):
    cal = float(food.get("calories", 0)) or 1
    protein = float(food.get("protein", 0))
    s = 0.0
    if cal <= remaining_cal:
        s += 40
    else:
        s -= 30
    density = protein * 4 / cal            # share of calories from protein
    if goal in ("muscle_building", "weight_gain"):
        s += 60 * density + (10 if cal >= 400 else 0)
    elif goal == "weight_loss":
        s += 50 * density + (20 if cal <= 450 else -10)
    else:
        s += 40 * density
    if remaining_protein > 0:
        s += min(20, protein / remaining_protein * 20)
    return s


def recommend(foods, profile, remaining, limit=6):
    goal = profile.get("goal")
    rc = float(remaining.get("calories", 0))
    rp = float(remaining.get("protein", 0))
    ok = [f for f in foods if eligible(f, profile.get("preference"), profile.get("allergies"))]
    ranked = sorted(ok, key=lambda f: score(f, goal, rc, rp), reverse=True)[:limit]
    out = []
    for f in ranked:
        reason = "Fits your remaining calories" if float(f["calories"]) <= rc else "Higher than remaining calories"
        if float(f["protein"]) >= 20:
            reason += "; good protein source"
        out.append({**f, "reason": reason})
    return out
