package com.smartbite.controller;

import com.smartbite.config.ApiException;
import com.smartbite.dto.Dtos.ProfileUpdate;
import com.smartbite.model.*;
import com.smartbite.repository.*;
import com.smartbite.security.CurrentUser;
import com.smartbite.service.FitnessClient;
import java.time.LocalDate;
import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** Fitness users only (enforced in SecurityConfig). Java does auth + data access; Flask does the calculations. */
@RestController
@RequestMapping("/api/fitness")
public class FitnessController {
    private final FitnessProfileRepository profiles;
    private final NutritionHistoryRepository history;
    private final OrderItemRepository orderItems;
    private final FoodItemRepository foods;
    private final CurrentUser current;
    private final FitnessClient client;

    public FitnessController(FitnessProfileRepository profiles, NutritionHistoryRepository history,
                             OrderItemRepository orderItems, FoodItemRepository foods,
                             CurrentUser current, FitnessClient client) {
        this.profiles = profiles; this.history = history; this.orderItems = orderItems;
        this.foods = foods; this.current = current; this.client = client;
    }

    private FitnessProfile profile(User u) {
        return profiles.findByUser(u).orElseThrow(() -> new ApiException(404, "Fitness profile not found"));
    }

    private Map<String, Object> profileMap(FitnessProfile p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("age", p.age); m.put("heightCm", p.heightCm); m.put("weightKg", p.weightKg); m.put("gender", p.gender);
        m.put("activity", p.activity); m.put("goal", p.goal); m.put("preference", p.preference);
        m.put("allergies", p.allergies); m.put("calorieTarget", p.calorieTarget); m.put("proteinTarget", p.proteinTarget);
        m.put("carbTarget", p.carbTarget); m.put("fatTarget", p.fatTarget);
        return m;
    }

    /** Estimated targets from Flask, then any user adjustments on top. */
    private Map<String, Object> targets(FitnessProfile p) {
        Map<String, Object> body = new HashMap<>();
        body.put("weight", p.weightKg); body.put("height", p.heightCm); body.put("age", p.age);
        body.put("gender", p.gender); body.put("activity", p.activity); body.put("goal", p.goal);
        Map<String, Object> t = new HashMap<>(client.postMap("/api/fitness/calculate-calories", body));
        if (p.calorieTarget != null) t.put("calories", p.calorieTarget);
        if (p.proteinTarget != null) t.put("protein", p.proteinTarget);
        if (p.carbTarget != null) t.put("carbs", p.carbTarget);
        if (p.fatTarget != null) t.put("fat", p.fatTarget);
        return t;
    }

    private Map<String, Object> macros(Map<String, Object> t) {
        Map<String, Object> m = new HashMap<>();
        for (String k : List.of("calories", "protein", "carbs", "fat")) m.put(k, t.get(k));
        return m;
    }

    private List<Map<String, Object>> entries(User u, LocalDate from, LocalDate to) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (NutritionHistory h : history.findByUserAndEatenAtBetweenOrderByEatenAtDesc(
                u, from.atStartOfDay(), to.plusDays(1).atStartOfDay())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", h.id); m.put("date", h.eatenAt.toLocalDate().toString()); m.put("time", h.eatenAt.toString());
            m.put("foodName", h.foodName); m.put("quantity", h.quantity);
            m.put("calories", h.calories); m.put("protein", h.protein); m.put("carbs", h.carbs); m.put("fat", h.fat);
            out.add(m);
        }
        return out;
    }

    @GetMapping("/profile")
    public Map<String, Object> getProfile(Authentication a) { return profileMap(profile(current.get(a))); }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(Authentication a, @RequestBody ProfileUpdate b) {
        FitnessProfile p = profile(current.get(a));
        AuthController.applyProfile(p, b.age(), b.heightCm(), b.weightKg(), b.gender(), b.activity(),
                b.goal(), b.preference(), b.allergies());
        p.calorieTarget = target(b.calorieTarget(), 800, 6000, "Calorie");
        p.proteinTarget = target(b.proteinTarget(), 20, 400, "Protein");
        p.carbTarget = target(b.carbTarget(), 20, 900, "Carbohydrate");
        p.fatTarget = target(b.fatTarget(), 10, 300, "Fat");
        profiles.save(p);
        return profileMap(p);
    }

    private static Integer target(Integer v, int min, int max, String label) {
        if (v == null) return null;                       // null = use the automatic estimate
        if (v < min || v > max) throw new ApiException(400, label + " target must be between " + min + " and " + max);
        return v;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Authentication a) {
        User u = current.get(a);
        FitnessProfile p = profile(u);
        Map<String, Object> t = targets(p);
        List<Map<String, Object>> today = entries(u, LocalDate.now(), LocalDate.now());
        Map<String, Object> daily = client.postMap("/api/fitness/daily-summary",
                Map.of("targets", macros(t), "entries", today));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", u.fullName); out.put("profile", profileMap(p)); out.put("targets", t);
        out.put("daily", daily); out.put("today", today);
        return out;
    }

    @GetMapping("/progress")
    public Map<String, Object> progress(Authentication a, @RequestParam(defaultValue = "7") int days) {
        if (days != 7 && days != 30) throw new ApiException(400, "days must be 7 or 30");
        User u = current.get(a);
        Map<String, Object> t = targets(profile(u));
        LocalDate today = LocalDate.now();
        List<String> dayList = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) dayList.add(today.minusDays(i).toString());
        Map<String, Object> body = new HashMap<>();
        body.put("targets", macros(t));
        body.put("entries", entries(u, today.minusDays(days - 1), today));
        body.put("days", dayList);
        return client.postMap("/api/fitness/weekly-progress", body);
    }

    @GetMapping("/recommendations")
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> recommendations(Authentication a) {
        User u = current.get(a);
        FitnessProfile p = profile(u);
        Map<String, Object> t = targets(p);
        Map<String, Object> daily = client.postMap("/api/fitness/daily-summary",
                Map.of("targets", macros(t), "entries", entries(u, LocalDate.now(), LocalDate.now())));
        List<Map<String, Object>> candidates = new ArrayList<>();
        for (FoodItem f : foods.findAll()) {
            if (!Boolean.TRUE.equals(f.available) || !Boolean.TRUE.equals(f.restaurant.available)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.id); m.put("name", f.name); m.put("emoji", f.emoji); m.put("price", f.price);
            m.put("restaurant", f.restaurant.name); m.put("calories", f.calories); m.put("protein", f.protein);
            m.put("carbs", f.carbs); m.put("fat", f.fat); m.put("foodType", f.foodType);
            m.put("allergens", f.allergens == null ? "" : f.allergens);
            candidates.add(m);
        }
        Map<String, Object> prof = new HashMap<>();
        prof.put("goal", p.goal); prof.put("preference", p.preference); prof.put("allergies", p.allergies);
        Map<String, Object> body = new HashMap<>();
        body.put("foods", candidates); body.put("profile", prof); body.put("remaining", daily.get("remaining"));
        return client.postList("/api/fitness/recommend-food", body);
    }

    // ----- Mark as Eaten -----
    @GetMapping("/uneaten")
    public List<Map<String, Object>> uneaten(Authentication a) {
        User u = current.get(a);
        Set<Long> eaten = new HashSet<>();
        for (NutritionHistory h : history.findByUser(u)) if (h.orderItem != null) eaten.add(h.orderItem.id);
        List<Map<String, Object>> out = new ArrayList<>();
        for (OrderItem oi : orderItems.findByOrderUser(u)) {
            if ("CANCELLED".equals(oi.order.status) || eaten.contains(oi.id)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("orderItemId", oi.id); m.put("orderCode", oi.order.orderCode); m.put("name", oi.foodName);
            m.put("quantity", oi.quantity); m.put("calories", oi.calories * oi.quantity);
            m.put("protein", oi.protein * oi.quantity); m.put("status", oi.order.status);
            out.add(m);
        }
        return out;
    }

    @PostMapping("/eaten/{orderItemId}")
    @Transactional
    public Map<String, Object> markEaten(Authentication a, @PathVariable Long orderItemId) {
        User u = current.get(a);
        OrderItem oi = orderItems.findById(orderItemId).filter(x -> x.order.user.id.equals(u.id))
                .orElseThrow(() -> new ApiException(404, "Order item not found"));
        if ("CANCELLED".equals(oi.order.status)) throw new ApiException(400, "This order was cancelled");
        if (history.existsByUserAndOrderItem(u, oi)) throw new ApiException(409, "Already marked as eaten");
        NutritionHistory h = new NutritionHistory();
        h.user = u; h.orderItem = oi; h.foodName = oi.foodName; h.quantity = oi.quantity;
        h.calories = oi.calories * oi.quantity; h.protein = oi.protein * oi.quantity;
        h.carbs = oi.carbs * oi.quantity; h.fat = oi.fat * oi.quantity;
        history.save(h);
        return Map.of("message", oi.foodName + " added to today's nutrition");
    }

    @DeleteMapping("/history/{id}")
    public Map<String, String> removeEntry(Authentication a, @PathVariable Long id) {
        User u = current.get(a);
        NutritionHistory h = history.findById(id).filter(x -> x.user.id.equals(u.id))
                .orElseThrow(() -> new ApiException(404, "Entry not found"));
        history.delete(h);
        return Map.of("message", "Entry removed");
    }

    @GetMapping("/history")
    public List<Map<String, Object>> historyList(Authentication a, @RequestParam(defaultValue = "30") int days) {
        days = Math.max(1, Math.min(days, 90));
        return entries(current.get(a), LocalDate.now().minusDays(days - 1), LocalDate.now());
    }
}
