"""Totals, remaining targets and period summaries."""
from collections import OrderedDict


def totals(entries):
    t = {"calories": 0.0, "protein": 0.0, "carbs": 0.0, "fat": 0.0}
    for e in entries:
        for k in t:
            t[k] += float(e.get(k, 0) or 0)
    return {k: round(v, 1) for k, v in t.items()}


def remaining(targets, consumed):
    return {k: round(float(targets.get(k, 0)) - consumed.get(k, 0), 1) for k in consumed}


def daily_summary(targets, entries):
    c = totals(entries)
    return {"consumed": c, "targets": targets, "remaining": remaining(targets, c),
            "percent": {k: min(100, round(100 * c[k] / targets[k])) if targets.get(k) else 0
                        for k in c}}


def progress(targets, entries, days):
    """entries each carry 'date' (YYYY-MM-DD). Returns per-day totals for charts."""
    by_day = OrderedDict((d, []) for d in days)
    for e in entries:
        if e.get("date") in by_day:
            by_day[e["date"]].append(e)
    series = [{"date": d, **totals(v)} for d, v in by_day.items()]
    n = max(1, len(series))
    avg = {k: round(sum(s[k] for s in series) / n, 1) for k in ("calories", "protein", "carbs", "fat")}
    return {"days": series, "average": avg, "targets": targets}
