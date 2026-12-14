package com.smartbite.repository;

import com.smartbite.model.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NutritionHistoryRepository extends JpaRepository<NutritionHistory, Long> {
    List<NutritionHistory> findByUserAndEatenAtBetweenOrderByEatenAtDesc(User user, LocalDateTime from, LocalDateTime to);
    List<NutritionHistory> findByUser(User user);
    boolean existsByUserAndOrderItem(User user, OrderItem orderItem);
}
