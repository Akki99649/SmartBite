package com.smartbite.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "nutrition_history",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "order_item_id"}),
        indexes = @Index(name = "idx_nutrition_user_time", columnList = "user_id"))
public class NutritionHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id", nullable = false) public User user;
    @ManyToOne @JoinColumn(name = "order_item_id") public OrderItem orderItem;
    @Column(nullable = false) public String foodName;
    @Column(nullable = false) public Integer quantity;
    @Column(nullable = false) public Double calories;
    @Column(nullable = false) public Double protein;
    @Column(nullable = false) public Double carbs;
    @Column(nullable = false) public Double fat;
    @Column(nullable = false) public LocalDateTime eatenAt = LocalDateTime.now();
}
