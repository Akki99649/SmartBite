package com.smartbite.config;

import com.smartbite.model.*;
import com.smartbite.repository.*;
import java.security.SecureRandom;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Runs at start-up: creates the admin account (once) and demo data (once). */
@Component
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final RestaurantRepository restaurants;
    private final FoodCategoryRepository categories;
    private final FoodItemRepository foods;
    private final CouponRepository coupons;
    private final PasswordEncoder encoder;
    @Value("${smartbite.admin.email}") String adminEmail;
    @Value("${smartbite.admin.password}") String adminPassword;

    public DataSeeder(UserRepository users, RestaurantRepository restaurants, FoodCategoryRepository categories,
                      FoodItemRepository foods, CouponRepository coupons, PasswordEncoder encoder) {
        this.users = users; this.restaurants = restaurants; this.categories = categories;
        this.foods = foods; this.coupons = coupons; this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        seedAdmin();
        if (restaurants.count() == 0) seedCatalog();
    }

    private void seedAdmin() {
        if (users.countByRole("ADMIN") > 0) return;
        String pw = adminPassword;
        boolean generated = pw == null || pw.isBlank();
        if (generated) {
            String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
            SecureRandom r = new SecureRandom();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 14; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
            pw = sb.toString();
        }
        User a = new User();
        a.fullName = "SmartBite Admin"; a.email = adminEmail.toLowerCase(); a.phone = "0000000000";
        a.passwordHash = encoder.encode(pw); a.role = "ADMIN"; a.address = "HQ";
        users.save(a);
        System.out.println("=============================================================");
        System.out.println(" Admin account created: " + a.email);
        if (generated) System.out.println(" One-time generated password: " + pw + "   (shown only now - save it)");
        else System.out.println(" Password: taken from SMARTBITE_ADMIN_PASSWORD");
        System.out.println("=============================================================");
    }

    private FoodCategory cat(String name, String emoji) {
        FoodCategory c = new FoodCategory(); c.name = name; c.emoji = emoji; return categories.save(c);
    }

    private Restaurant rest(String name, String desc, String addr, String cuisine, double rating, String info, String emoji) {
        Restaurant r = new Restaurant(); r.name = name; r.description = desc; r.address = addr; r.cuisine = cuisine;
        r.rating = rating; r.deliveryInfo = info; r.emoji = emoji; r.available = true; return restaurants.save(r);
    }

    private void food(Restaurant r, FoodCategory c, String name, String emoji, double price, double cal, double p,
                      double carb, double fat, String type, String allergens, String ingredients, String desc) {
        FoodItem f = new FoodItem(); f.restaurant = r; f.category = c; f.name = name; f.emoji = emoji; f.price = price;
        f.calories = cal; f.protein = p; f.carbs = carb; f.fat = fat; f.foodType = type; f.allergens = allergens;
        f.ingredients = ingredients; f.description = desc; f.available = true; foods.save(f);
    }

    private void seedCatalog() {
        FoodCategory breakfast = cat("Breakfast", "🍳"), lunch = cat("Lunch", "🍛"), dinner = cat("Dinner", "🍽️"),
                snacks = cat("Snacks", "🥨"), drinks = cat("Beverages", "🥤"), salads = cat("Salads", "🥗"),
                healthy = cat("Healthy Meals", "🥑"), protein = cat("Protein-Rich", "💪"), veg = cat("Vegetarian", "🥦"),
                nonveg = cat("Non-Vegetarian", "🍗"), vegan = cat("Vegan", "🌱"), dessert = cat("Desserts", "🍰");

        Restaurant green = rest("Green Bowl Kitchen", "Fresh bowls, salads and plant-based meals.", "12 MG Road, Bengaluru", "Healthy", 4.6, "25-35 min | Free delivery above ₹500", "🥗");
        Restaurant spice = rest("Spice Route", "Classic North and South Indian comfort food.", "45 Indiranagar, Bengaluru", "Indian", 4.4, "30-40 min | ₹40 delivery", "🍛");
        Restaurant power = rest("Protein Palace", "High-protein meals designed for gym-goers.", "8 Koramangala, Bengaluru", "Fitness", 4.7, "20-30 min | ₹40 delivery", "💪");
        Restaurant pasta = rest("Pasta Piazza", "Hand-made pasta, pizza and Italian classics.", "27 Church Street, Bengaluru", "Italian", 4.3, "30-45 min | ₹40 delivery", "🍝");
        Restaurant wok = rest("Dragon Wok", "Wok-tossed noodles, rice and Chinese favourites.", "3 HSR Layout, Bengaluru", "Chinese", 4.2, "30-40 min | ₹40 delivery", "🥡");
        Restaurant sweet = rest("Sweet Tooth Cafe", "Coffee, smoothies, desserts and light bites.", "19 Jayanagar, Bengaluru", "Cafe", 4.5, "20-30 min | ₹40 delivery", "☕");

        // allergen tokens used everywhere: Milk, Peanuts, Tree nuts, Soy, Gluten, Eggs
        food(green, salads, "Quinoa Veggie Bowl", "🥗", 249, 380, 14, 58, 9, "VEGAN", "", "Quinoa, Chickpeas, Cucumber, Tomato, Olive oil, Lemon", "Light quinoa bowl with chickpeas and crunchy vegetables.");
        food(green, healthy, "Avocado Chickpea Salad", "🥑", 269, 340, 12, 36, 17, "VEGAN", "", "Avocado, Chickpeas, Spinach, Cherry tomato, Olive oil", "Creamy avocado with protein-rich chickpeas.");
        food(green, vegan, "Tofu Stir-fry Bowl", "🍲", 289, 420, 24, 44, 15, "VEGAN", "Soy", "Tofu, Brown rice, Broccoli, Soy sauce, Garlic", "Seared tofu and vegetables over brown rice.");
        food(green, breakfast, "Overnight Oats with Berries", "🥣", 189, 310, 11, 48, 8, "VEG", "Milk,Gluten,Tree nuts", "Oats, Milk, Almonds, Blueberries, Honey", "Creamy oats soaked overnight with fresh berries.");
        food(spice, lunch, "Paneer Butter Masala Meal", "🍛", 299, 650, 24, 62, 33, "VEG", "Milk,Gluten", "Paneer, Tomato, Butter, Cream, Chapati, Spices", "Rich paneer curry with two chapatis.");
        food(spice, breakfast, "Masala Dosa", "🥞", 149, 390, 9, 62, 12, "VEGAN", "", "Rice, Urad dal, Potato, Onion, Spices", "Crisp dosa with spiced potato filling.");
        food(spice, dinner, "Chicken Biryani", "🍚", 329, 720, 34, 82, 26, "NON_VEG", "Milk", "Basmati rice, Chicken, Yogurt, Onion, Spices", "Fragrant dum biryani with raita.");
        food(spice, snacks, "Veg Samosa (2 pcs)", "🥟", 79, 280, 5, 34, 14, "VEGAN", "Gluten", "Potato, Peas, Wheat flour, Spices", "Crispy samosas with mint chutney.");
        food(power, protein, "Grilled Chicken Rice Bowl", "🍗", 349, 520, 45, 55, 11, "NON_VEG", "", "Chicken breast, Brown rice, Broccoli, Olive oil, Garlic", "Lean grilled chicken with brown rice and greens.");
        food(power, protein, "Egg White Omelette Wrap", "🌯", 199, 330, 28, 30, 9, "EGG", "Eggs,Gluten", "Egg whites, Whole-wheat wrap, Spinach, Tomato", "High-protein wrap, low in fat.");
        food(power, protein, "Paneer Tikka Protein Plate", "🧆", 319, 480, 38, 20, 26, "VEG", "Milk", "Paneer, Yogurt, Bell pepper, Spices", "Grilled paneer tikka with mint dip.");
        food(power, drinks, "Whey Banana Shake", "🥤", 179, 290, 30, 32, 4, "VEG", "Milk", "Whey protein, Banana, Milk, Ice", "Post-workout protein shake.");
        food(power, nonveg, "Salmon & Sweet Potato", "🐟", 499, 560, 40, 42, 22, "NON_VEG", "", "Salmon, Sweet potato, Asparagus, Olive oil", "Baked salmon with roasted sweet potato.");
        food(pasta, dinner, "Penne Alfredo", "🍝", 329, 680, 20, 72, 34, "VEG", "Milk,Gluten", "Penne, Cream, Parmesan, Butter, Garlic", "Creamy alfredo pasta.");
        food(pasta, dinner, "Margherita Pizza", "🍕", 349, 760, 28, 90, 28, "VEG", "Milk,Gluten", "Pizza dough, Mozzarella, Tomato, Basil", "Classic thin-crust margherita.");
        food(pasta, healthy, "Whole-wheat Veggie Pasta", "🥦", 279, 450, 16, 70, 12, "VEGAN", "Gluten", "Whole-wheat pasta, Zucchini, Tomato, Olive oil, Garlic", "Lighter pasta with roasted vegetables.");
        food(wok, lunch, "Veg Hakka Noodles", "🍜", 189, 520, 12, 78, 17, "VEGAN", "Soy,Gluten", "Noodles, Cabbage, Carrot, Soy sauce, Garlic", "Wok-tossed noodles with crunchy veggies.");
        food(wok, nonveg, "Chicken Manchurian Rice", "🥡", 259, 680, 30, 85, 22, "NON_VEG", "Soy,Eggs", "Chicken, Rice, Soy sauce, Corn flour, Garlic", "Chicken manchurian with fried rice.");
        food(wok, snacks, "Peanut Chilli Paneer", "🌶️", 239, 430, 20, 24, 28, "VEG", "Milk,Peanuts,Soy", "Paneer, Peanuts, Soy sauce, Chilli, Bell pepper", "Spicy paneer with roasted peanuts.");
        food(sweet, dessert, "Chocolate Brownie", "🍫", 129, 410, 5, 52, 21, "EGG", "Milk,Eggs,Gluten,Tree nuts", "Chocolate, Butter, Flour, Eggs, Walnuts", "Warm fudgy walnut brownie.");
        food(sweet, dessert, "Fruit Yogurt Parfait", "🍓", 149, 230, 9, 36, 5, "VEG", "Milk,Tree nuts", "Greek yogurt, Strawberry, Granola, Honey, Almonds", "Layered yogurt with berries and granola.");
        food(sweet, drinks, "Cold Coffee", "☕", 119, 210, 6, 30, 8, "VEG", "Milk", "Coffee, Milk, Sugar, Ice", "Chilled coffee with milk.");
        food(sweet, drinks, "Green Detox Smoothie", "🥬", 159, 170, 4, 34, 2, "VEGAN", "", "Spinach, Apple, Cucumber, Lemon, Ginger", "Refreshing green smoothie.");
        food(sweet, snacks, "Peanut Butter Toast", "🍞", 99, 320, 12, 34, 16, "VEGAN", "Peanuts,Gluten", "Whole-wheat bread, Peanut butter, Banana", "Toast with peanut butter and banana.");

        Coupon c1 = new Coupon(); c1.code = "SMART10"; c1.percent = 10; c1.minOrder = 200.0; coupons.save(c1);
        Coupon c2 = new Coupon(); c2.code = "FIT50"; c2.flatAmount = 50.0; c2.minOrder = 300.0; coupons.save(c2);
    }
}
