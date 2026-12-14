package com.smartbite.controller;

import com.smartbite.config.ApiException;
import com.smartbite.model.*;
import com.smartbite.repository.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.*;

/** Public, read-only catalogue endpoints. */
@RestController
@RequestMapping("/api")
public class CatalogController {
    private final RestaurantRepository restaurants;
    private final FoodCategoryRepository categories;
    private final FoodItemRepository foods;

    public CatalogController(RestaurantRepository r, FoodCategoryRepository c, FoodItemRepository f) {
        this.restaurants = r; this.categories = c; this.foods = f;
    }

    private static boolean has(String hay, String needle) {
        return hay != null && hay.toLowerCase().contains(needle.toLowerCase());
    }

    @GetMapping("/restaurants")
    public List<Restaurant> restaurants(@RequestParam(required = false) String q, @RequestParam(required = false) String cuisine) {
        return restaurants.findAll().stream()
                .filter(r -> q == null || q.isBlank() || has(r.name, q) || has(r.description, q) || has(r.cuisine, q))
                .filter(r -> cuisine == null || cuisine.isBlank() || cuisine.equalsIgnoreCase(r.cuisine))
                .collect(Collectors.toList());
    }

    @GetMapping("/restaurants/{id}")
    public Restaurant restaurant(@PathVariable Long id) {
        return restaurants.findById(id).orElseThrow(() -> new ApiException(404, "Restaurant not found"));
    }

    @GetMapping("/categories")
    public List<FoodCategory> categories() { return categories.findAll(); }

    @GetMapping("/foods")
    public List<FoodItem> foods(@RequestParam(required = false) String q, @RequestParam(required = false) Long categoryId,
                                @RequestParam(required = false) Long restaurantId, @RequestParam(required = false) String type) {
        return foods.findAll().stream()
                .filter(f -> q == null || q.isBlank() || has(f.name, q) || has(f.ingredients, q) || has(f.description, q))
                .filter(f -> categoryId == null || f.category.id.equals(categoryId))
                .filter(f -> restaurantId == null || f.restaurant.id.equals(restaurantId))
                .filter(f -> type == null || type.isBlank() || type.equalsIgnoreCase(f.foodType))
                .collect(Collectors.toList());
    }

    @GetMapping("/foods/{id}")
    public FoodItem food(@PathVariable Long id) {
        return foods.findById(id).orElseThrow(() -> new ApiException(404, "Food not found"));
    }

    /** Ingredient module: every ingredient with the foods that contain it. */
    @GetMapping("/ingredients")
    public List<Map<String, Object>> ingredients(@RequestParam(required = false) String q) {
        Map<String, List<String>> map = new TreeMap<>();
        for (FoodItem f : foods.findAll()) {
            if (f.ingredients == null) continue;
            for (String ing : f.ingredients.split(",")) {
                String k = ing.trim();
                if (!k.isEmpty()) map.computeIfAbsent(k, x -> new ArrayList<>()).add(f.name);
            }
        }
        List<Map<String, Object>> out = new ArrayList<>();
        map.forEach((k, v) -> {
            if (q == null || q.isBlank() || has(k, q)) out.add(Map.of("name", k, "foods", v));
        });
        return out;
    }
}
