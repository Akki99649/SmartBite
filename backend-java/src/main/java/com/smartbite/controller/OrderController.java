package com.smartbite.controller;

import com.smartbite.config.ApiException;
import com.smartbite.dto.Dtos.PlaceOrder;
import com.smartbite.model.OrderEntity;
import com.smartbite.model.User;
import com.smartbite.repository.OrderRepository;
import com.smartbite.security.CurrentUser;
import com.smartbite.service.ShopService;
import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final ShopService shop;
    private final OrderRepository orders;
    private final CurrentUser current;

    public OrderController(ShopService shop, OrderRepository orders, CurrentUser current) {
        this.shop = shop; this.orders = orders; this.current = current;
    }

    @PostMapping
    public Map<String, Object> place(Authentication a, @RequestBody PlaceOrder b) {
        OrderEntity o = shop.place(current.get(a), b.address(), b.paymentMethod(), b.coupon());
        return shop.orderMap(o, true);
    }

    @GetMapping
    public List<Map<String, Object>> mine(Authentication a) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (OrderEntity o : orders.findByUserOrderByCreatedAtDesc(current.get(a))) out.add(shop.orderMap(o, true));
        return out;
    }

    @GetMapping("/{id}")
    public Map<String, Object> one(Authentication a, @PathVariable Long id) {
        User u = current.get(a);
        OrderEntity o = orders.findById(id).filter(x -> x.user.id.equals(u.id))
                .orElseThrow(() -> new ApiException(404, "Order not found"));   // other users' orders look non-existent
        return shop.orderMap(o, true);
    }

    @PostMapping("/{id}/cancel")
    public Map<String, String> cancel(Authentication a, @PathVariable Long id) {
        shop.cancel(current.get(a), id);
        return Map.of("message", "Order cancelled");
    }
}
