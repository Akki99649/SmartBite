"""BMR / TDEE / calorie + macro targets. Estimates only - not medical advice."""

ACTIVITY = {
    "sedentary": 1.2,
    "light": 1.375,
    "moderate": 1.55,
    "active": 1.725,
    "very_active": 1.9,
}

GOAL_ADJUST = {          # kcal added to TDEE
    "weight_loss": -500,
    "weight_gain": 400,
    "muscle_building": 300,
    "maintenance": 0,
    "general_fitness": 0,
}

PROTEIN_PER_KG = {
    "weight_loss": 1.6,
    "weight_gain": 1.4,
    "muscle_building": 1.8,
    "maintenance": 1.2,
    "general_fitness": 1.3,
}


def bmr(weight_kg, height_cm, age, gender):
    """Mifflin-St Jeor. Unknown gender -> average of both formulas."""
    base = 10 * weight_kg + 6.25 * height_cm - 5 * age
    g = (gender or "").lower()
    if g == "male":
        return base + 5
    if g == "female":
        return base - 161
    return base - 78


def calculate(weight_kg, height_cm, age, gender, activity, goal):
    b = bmr(weight_kg, height_cm, age, gender)
    tdee = b * ACTIVITY.get(activity, 1.2)
    target = max(1200, tdee + GOAL_ADJUST.get(goal, 0))
    protein = round(weight_kg * PROTEIN_PER_KG.get(goal, 1.3))
    fat = round(target * 0.25 / 9)
    carbs = max(0, round((target - protein * 4 - fat * 9) / 4))
    return {
        "bmr": round(b),
        "tdee": round(tdee),
        "calories": round(target),
        "protein": protein,
        "carbs": carbs,
        "fat": fat,
        "disclaimer": "These are estimates, not a medical prescription. "
                      "Consult a doctor or dietitian for personal advice.",
    }
