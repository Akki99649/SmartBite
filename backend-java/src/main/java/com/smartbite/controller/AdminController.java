package com.smartbite.controller;

import com.smartbite.config.ApiException;
import com.smartbite.dto.Dtos.*;
import com.smartbite.model.*;
import com.smartbite.repository.*;
import com.smartbite.service.ShopService;
import java.util.*;
import org.springframework.web.bind.annotation.*;

/** Every route here requires ROLE_ADMIN (SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final UserRepository users;
    private final RestaurantRepository restaurants;
    private final FoodCategoryRepository categories;
    private final FoodItemRepository foods;
    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final PaymentRepository payments;
    private final CouponRepository coupons;
    private final ShopService shop;

    public AdminController(UserRepository users, RestaurantRepository restaurants, FoodCategoryRepository categories,
                           FoodItemRepository foods, OrderRepository orders, OrderItemRepository orderItems,
                           PaymentRepository payments, CouponRepository coupons, ShopService shop) {
        this.users = users; this.restaurants = restaurants; this.categories = categories; this.foods = foods;
        this.orders = orders; this.orderItems = orderItems; this.payments = payments; this.coupons = coupons; this.shop = shop;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalUsers", users.countByRole("USER") + users.countByRole("FITNESS"));
        m.put("regularUsers", users.countByRole("USER"));
        m.put("fitnessUsers", users.countByRole("FITNESS"));
        List<OrderEntity> all = orders.findAllByOrderByCreatedAtDesc();
        double revenue = 0; Map<String, Integer> byStatus = new LinkedHashMap<>();
        for (OrderEntity o : all) {
            byStatus.merge(o.status, 1, Integer::sum);
            if (!"CANCELLED".equals(o.status)) revenue += o.total;
        }
        m.put("totalOrders", all.size()); m.put("revenue", Math.round(revenue * 100.0) / 100.0);
        m.put("ordersByStatus", byStatus);
        Map<String, Integer> sold = new HashMap<>();
        for (OrderItem i : orderItems.findAll()) if (!"CANCELLED".equals(i.order.status)) sold.merge(i.foodName, i.quantity, Integer::sum);
        List<Map<String, Object>> top = new ArrayList<>();
        sold.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(5)
                .forEach(e -> top.add(Map.of("name", e.getKey(), "quantity", e.getValue())));
        m.put("topFoods", top);
        List<Map<String, Object>> recent = new ArrayList<>();
        for (OrderEntity o : all.stream().limit(8).toList()) recent.add(shop.orderMap(o, false));
        m.put("recentActivity", recent);
        return m;
    }

    @GetMapping("/users")
    public List<User> users() { return users.findAll(); }   // passwordHash is @JsonIgnore

    // ----- restaurants -----
    @PostMapping("/restaurants")
    public Restaurant addRestaurant(@RequestBody Restaurant r) {
        if (r.name == null || r.name.isBlank()) throw new ApiException(400, "Restaurant name is required");
        r.id = null; return restaurants.save(r);
    }

    @PutMapping("/restaurants/{id}")
    public Restaurant updateRestaurant(@PathVariable Long id, @RequestBody Restaurant r) {
        restaurants.findById(id).orElseThrow(() -> new ApiException(404, "Restaurant not found"));
        if (r.name == null || r.name.isBlank()) throw new ApiException(400, "Restaurant name is required");
        r.id = id; return restaurants.save(r);
    }

    @DeleteMapping("/restaurants/{id}")
    public Map<String, String> deleteRestaurant(@PathVariable Long id) {
        Restaurant r = restaurants.findById(id).orElseThrow(() -> new ApiException(404, "Restaurant not found"));
        if (!foods.findByRestaurant(r).isEmpty())
            throw new ApiException(409, "Restaurant still has food items. Delete them first or mark the restaurant unavailable.");
        restaurants.delete(r);
        return Map.of("message", "Restaurant deleted");
    }

    // ----- categories -----
    @PostMapping("/categories")
    public FoodCategory addCategory(@RequestBody FoodCategory c) {
        if (c.name == null || c.name.isBlank()) throw new ApiException(400, "Category name is required");
        c.id = null; return categories.save(c);
    }

    // ----- foods -----
    private FoodItem apply(FoodItem f, FoodRequest b) {
        if (b.name() == null || b.name().isBlank()) throw new ApiException(400, "Food name is required");
        if (b.price() == null || b.price() <= 0) throw new ApiException(400, "Price must be greater than 0");
        if (!List.of("VEG", "NON_VEG", "VEGAN", "EGG").contains(b.foodType())) throw new ApiException(400, "Invalid food type");
        f.restaurant = restaurants.findById(b.restaurantId() == null ? -1 : b.restaurantId())
                .orElseThrow(() -> new ApiException(400, "Choose a valid restaurant"));
        f.category = categories.findById(b.categoryId() == null ? -1 : b.categoryId())
                .orElseThrow(() -> new ApiException(400, "Choose a valid category"));
        f.name = b.name().trim(); f.description = b.description(); f.emoji = b.emoji() == null || b.emoji().isBlank() ? "🍲" : b.emoji();
        f.price = b.price(); f.ingredients = b.ingredients(); f.allergens = b.allergens() == null ? "" : b.allergens();
        f.calories = nz(b.calories()); f.protein = nz(b.protein()); f.carbs = nz(b.carbs()); f.fat = nz(b.fat());
        f.foodType = b.foodType(); f.available = b.available() == null || b.available();
        return foods.save(f);
    }

    private static double nz(Double d) {
        if (d != null && d < 0) throw new ApiException(400, "Nutrition values cannot be negative");
        return d == null ? 0 : d;
    }

    @PostMapping("/foods")
    public FoodItem addFood(@RequestBody FoodRequest b) { return apply(new FoodItem(), b); }

    @PutMapping("/foods/{id}")
    public FoodItem updateFood(@PathVariable Long id, @RequestBody FoodRequest b) {
        return apply(foods.findById(id).orElseThrow(() -> new ApiException(404, "Food not found")), b);
    }

    @DeleteMapping("/foods/{id}")
    public Map<String, String> deleteFood(@PathVariable Long id) {
        FoodItem f = foods.findById(id).orElseThrow(() -> new ApiException(404, "Food not found"));
        try {
            foods.delete(f);
        } catch (Exception e) {
            throw new ApiException(409, "This food is in carts or past orders. Mark it unavailable instead.");
        }
        return Map.of("message", "Food deleted");
    }

    // ----- orders & payments -----
    @GetMapping("/orders")
    public List<Map<String, Object>> allOrders() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (OrderEntity o : orders.findAllByOrderByCreatedAtDesc()) out.add(shop.orderMap(o, true));
        return out;
    }

    @PutMapping("/orders/{id}/status")
    public Map<String, String> status(@PathVariable Long id, @RequestBody StatusUpdate b) {
        shop.updateStatus(id, b.status());
        return Map.of("message", "Status updated");
    }

    @GetMapping("/payments")
    public List<Map<String, Object>> allPayments() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Payment p : payments.findAll()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.id); m.put("orderCode", p.order.orderCode); m.put("amount", p.amount); m.put("method", p.method);
            m.put("transactionRef", p.transactionRef); m.put("status", p.status); m.put("paidAt", p.paidAt);
            out.add(m);
        }
        return out;
    }

    @GetMapping("/coupons")
    public List<Coupon> allCoupons() { return coupons.findAll(); }
}
