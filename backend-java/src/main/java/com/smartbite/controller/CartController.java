package com.smartbite.controller;

import com.smartbite.config.ApiException;
import com.smartbite.dto.Dtos.*;
import com.smartbite.security.CurrentUser;
import com.smartbite.service.ShopService;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {
    private final ShopService shop;
    private final CurrentUser current;

    public CartController(ShopService shop, CurrentUser current) { this.shop = shop; this.current = current; }

    @GetMapping
    public Map<String, Object> view(Authentication a, @RequestParam(required = false) String coupon) {
        return shop.cartView(current.get(a), coupon);
    }

    @PostMapping
    public Map<String, Object> add(Authentication a, @RequestBody CartAdd b) {
        if (b.foodId() == null) throw new ApiException(400, "foodId is required");
        shop.addToCart(current.get(a), b.foodId(), b.quantity() == null ? 1 : b.quantity());
        return shop.cartView(current.get(a), null);
    }

    @PutMapping("/{foodId}")
    public Map<String, Object> set(Authentication a, @PathVariable Long foodId, @RequestBody CartSet b) {
        shop.setQuantity(current.get(a), foodId, b.quantity() == null ? 0 : b.quantity());
        return shop.cartView(current.get(a), null);
    }

    @DeleteMapping("/{foodId}")
    public Map<String, Object> remove(Authentication a, @PathVariable Long foodId) {
        shop.setQuantity(current.get(a), foodId, 0);
        return shop.cartView(current.get(a), null);
    }
}
