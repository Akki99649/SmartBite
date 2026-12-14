package com.smartbite.repository;

import com.smartbite.model.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByUserOrderById(User user);
    Optional<CartItem> findByUserAndFood(User user, FoodItem food);
    void deleteByUser(User user);
}
