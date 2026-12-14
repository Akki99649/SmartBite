package com.smartbite.repository;

import com.smartbite.model.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrder(OrderEntity order);
    List<OrderItem> findByOrderUser(User user);
}
