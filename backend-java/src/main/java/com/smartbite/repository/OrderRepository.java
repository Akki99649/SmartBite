package com.smartbite.repository;

import com.smartbite.model.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    List<OrderEntity> findByUserOrderByCreatedAtDesc(User user);
    List<OrderEntity> findAllByOrderByCreatedAtDesc();
}
