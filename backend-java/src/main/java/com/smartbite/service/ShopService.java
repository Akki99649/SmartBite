package com.smartbite.service;

import com.smartbite.config.ApiException;
import com.smartbite.model.*;
import com.smartbite.repository.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShopService {
    public record Pricing(double subtotal, double delivery, double discount, double total,
                          String couponCode, String couponMessage) {}

    private final CartItemRepository cart;
    private final FoodItemRepository foods;
    private final CouponRepository coupons;
    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final PaymentRepository payments;

    public ShopService(CartItemRepository cart, FoodItemRepository foods, CouponRepository coupons,
                       OrderRepository orders, OrderItemRepository orderItems, PaymentRepository payments) {
        this.cart = cart; this.foods = foods; this.coupons = coupons;
        this.orders = orders; this.orderItems = orderItems; this.payments = payments;
    }

    static double r2(double v) { return Math.round(v * 100.0) / 100.0; }

    // ---------- cart ----------
    @Transactional
    public void addToCart(User u, Long foodId, int qty) {
        if (qty < 1 || qty > 20) throw new ApiException(400, "Quantity must be 1-20");
        FoodItem f = availableFood(foodId);
        CartItem ci = cart.findByUserAndFood(u, f).orElseGet(() -> {
            CartItem c = new CartItem(); c.user = u; c.food = f; c.quantity = 0; return c; });
        ci.quantity = Math.min(20, ci.quantity + qty);
        cart.save(ci);
    }

    @Transactional
    public void setQuantity(User u, Long foodId, int qty) {
        FoodItem f = foods.findById(foodId).orElseThrow(() -> new ApiException(404, "Food not found"));
        Optional<CartItem> ci = cart.findByUserAndFood(u, f);
        if (ci.isEmpty()) return;
        if (qty <= 0) { cart.delete(ci.get()); return; }
        ci.get().quantity = Math.min(20, qty);
        cart.save(ci.get());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> cartView(User u, String coupon) {
        List<CartItem> items = cart.findByUserOrderById(u);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CartItem c : items) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("foodId", c.food.id); m.put("name", c.food.name); m.put("emoji", c.food.emoji);
            m.put("restaurant", c.food.restaurant.name); m.put("price", c.food.price);
            m.put("quantity", c.quantity); m.put("lineTotal", r2(c.food.price * c.quantity));
            m.put("calories", c.food.calories); m.put("available", c.food.available && c.food.restaurant.available);
            rows.add(m);
        }
        return Map.of("items", rows, "pricing", price(items, coupon));
    }

    private FoodItem availableFood(Long id) {
        FoodItem f = foods.findById(id).orElseThrow(() -> new ApiException(404, "Food not found"));
        if (!Boolean.TRUE.equals(f.available) || !Boolean.TRUE.equals(f.restaurant.available))
            throw new ApiException(400, f.name + " is currently unavailable");
        return f;
    }

    public Pricing price(List<CartItem> items, String code) {
        double sub = r2(items.stream().mapToDouble(i -> i.food.price * i.quantity).sum());
        double delivery = items.isEmpty() ? 0 : (sub >= 500 ? 0 : 40);
        double discount = 0; String applied = null, msg = null;
        if (code != null && !code.isBlank()) {
            Optional<Coupon> c = coupons.findByCodeIgnoreCase(code.trim());
            if (c.isEmpty() || !Boolean.TRUE.equals(c.get().active)) msg = "Invalid coupon";
            else if (sub < c.get().minOrder) msg = "Minimum order for this coupon is ₹" + c.get().minOrder.intValue();
            else {
                double d = c.get().percent > 0 ? sub * c.get().percent / 100.0 : c.get().flatAmount;
                discount = r2(Math.min(d, sub)); applied = c.get().code; msg = "Coupon applied";
            }
        }
        return new Pricing(sub, delivery, discount, r2(sub + delivery - discount), applied, msg);
    }

    // ---------- orders (single transaction: order + items + payment + clear cart) ----------
    @Transactional
    public OrderEntity place(User u, String address, String method, String coupon) {
        if (address == null || address.isBlank()) throw new ApiException(400, "Delivery address is required");
        if (!"COD".equals(method) && !"ONLINE_TEST".equals(method)) throw new ApiException(400, "Invalid payment method");
        List<CartItem> items = cart.findByUserOrderById(u);
        if (items.isEmpty()) throw new ApiException(400, "Your cart is empty");
        for (CartItem c : items) availableFood(c.food.id);          // re-validate availability on the server
        Pricing p = price(items, coupon);                            // re-calculate prices on the server
        if (coupon != null && !coupon.isBlank() && p.couponCode() == null) throw new ApiException(400, p.couponMessage());

        OrderEntity o = new OrderEntity();
        o.orderCode = "SB" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMdd"))
                + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        o.user = u; o.subtotal = p.subtotal(); o.deliveryCharge = p.delivery(); o.discount = p.discount();
        o.total = p.total(); o.couponCode = p.couponCode(); o.deliveryAddress = address.trim();
        orders.save(o);

        for (CartItem c : items) {
            OrderItem oi = new OrderItem();
            oi.order = o; oi.food = c.food; oi.foodName = c.food.name; oi.price = c.food.price; oi.quantity = c.quantity;
            oi.calories = c.food.calories; oi.protein = c.food.protein; oi.carbs = c.food.carbs; oi.fat = c.food.fat;
            orderItems.save(oi);
        }
        Payment pay = new Payment();
        pay.order = o; pay.amount = o.total; pay.method = method;
        pay.transactionRef = ("COD".equals(method) ? "COD-" : "TEST-") + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        pay.status = "COD".equals(method) ? "PENDING" : "SUCCESS";
        payments.save(pay);
        cart.deleteByUser(u);
        return o;
    }

    @Transactional
    public void cancel(User u, Long orderId) {
        OrderEntity o = orders.findById(orderId).filter(x -> x.user.id.equals(u.id))
                .orElseThrow(() -> new ApiException(404, "Order not found"));
        if (!"PLACED".equals(o.status) && !"CONFIRMED".equals(o.status))
            throw new ApiException(400, "Order can no longer be cancelled (status: " + o.status + ")");
        o.status = "CANCELLED"; orders.save(o);
        payments.findByOrder(o).ifPresent(p -> { if ("SUCCESS".equals(p.status)) p.status = "REFUNDED"; payments.save(p); });
    }

    @Transactional
    public void updateStatus(Long orderId, String status) {
        List<String> ok = List.of("PLACED", "CONFIRMED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED");
        if (!ok.contains(status)) throw new ApiException(400, "Invalid status");
        OrderEntity o = orders.findById(orderId).orElseThrow(() -> new ApiException(404, "Order not found"));
        o.status = status; orders.save(o);
        payments.findByOrder(o).ifPresent(p -> {
            if ("DELIVERED".equals(status) && "PENDING".equals(p.status)) p.status = "SUCCESS";   // cash collected
            if ("CANCELLED".equals(status) && "SUCCESS".equals(p.status)) p.status = "REFUNDED";
            payments.save(p);
        });
    }

    public Map<String, Object> orderMap(OrderEntity o, boolean withItems) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.id); m.put("orderCode", o.orderCode); m.put("status", o.status);
        m.put("subtotal", o.subtotal); m.put("deliveryCharge", o.deliveryCharge); m.put("discount", o.discount);
        m.put("total", o.total); m.put("couponCode", o.couponCode); m.put("deliveryAddress", o.deliveryAddress);
        m.put("createdAt", o.createdAt); m.put("customer", o.user.fullName);
        payments.findByOrder(o).ifPresent(p -> {
            m.put("paymentMethod", p.method); m.put("paymentStatus", p.status); m.put("transactionRef", p.transactionRef);
            m.put("paymentNote", "ONLINE_TEST".equals(p.method) ? "Simulated test payment - no real money moved" : "Pay cash on delivery");
        });
        if (withItems) {
            List<Map<String, Object>> its = new ArrayList<>();
            for (OrderItem i : orderItems.findByOrder(o)) {
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("id", i.id); x.put("name", i.foodName); x.put("price", i.price); x.put("quantity", i.quantity);
                x.put("calories", i.calories); x.put("protein", i.protein); x.put("carbs", i.carbs); x.put("fat", i.fat);
                its.add(x);
            }
            m.put("items", its);
        }
        return m;
    }
}
