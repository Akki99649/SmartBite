"""SmartBite fitness microservice. Called ONLY by the Java backend (which handles auth)."""
import os
from flask import Flask, request, jsonify
from calorie_calculator import calculate
from nutrition_calculator import totals, daily_summary, progress
from recommendation_engine import recommend

app = Flask(__name__)
SHARED_KEY = os.environ.get("FITNESS_SERVICE_KEY", "dev-shared-key")


@app.before_request
def check_key():
    if request.path.startswith("/api/") and request.headers.get("X-Service-Key") != SHARED_KEY:
        return jsonify(error="Forbidden"), 403


def body(*required):
    data = request.get_json(silent=True) or {}
    missing = [r for r in required if data.get(r) in (None, "")]
    if missing:
        return None, (jsonify(error="Missing fields: " + ", ".join(missing)), 400)
    return data, None


@app.get("/health")
def health():
    return jsonify(status="ok")


@app.post("/api/fitness/calculate-calories")
def calc():
    d, err = body("weight", "height", "age", "activity", "goal")
    if err: return err
    try:
        w, h, a = float(d["weight"]), float(d["height"]), int(d["age"])
        if not (20 <= w <= 400 and 100 <= h <= 250 and 10 <= a <= 100):
            return jsonify(error="Values out of range"), 400
    except (TypeError, ValueError):
        return jsonify(error="Invalid numbers"), 400
    return jsonify(calculate(w, h, a, d.get("gender"), d["activity"], d["goal"]))


@app.post("/api/fitness/analyze-nutrition")
def analyze():
    d, err = body("entries")
    if err: return err
    return jsonify(totals(d["entries"]))


@app.post("/api/fitness/recommend-food")
def rec():
    d, err = body("foods", "profile", "remaining")
    if err: return err
    return jsonify(recommend(d["foods"], d["profile"], d["remaining"]))


@app.post("/api/fitness/daily-summary")
def daily():
    d, err = body("targets", "entries")
    if err: return err
    return jsonify(daily_summary(d["targets"], d["entries"]))


@app.post("/api/fitness/weekly-progress")
def weekly():
    d, err = body("targets", "entries", "days")
    if err: return err
    return jsonify(progress(d["targets"], d["entries"], d["days"]))


if __name__ == "__main__":
    app.run(host="127.0.0.1", port=5000, debug=False)
