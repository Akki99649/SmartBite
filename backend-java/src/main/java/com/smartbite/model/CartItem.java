package com.smartbite.model;

import jakarta.persistence.*;

@Entity
@Table(name = "cart_items", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "food_item_id"}))
public class CartItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id", nullable = false) public User user;
    @ManyToOne(optional = false) @JoinColumn(name = "food_item_id", nullable = false) public FoodItem food;
    @Column(nullable = false) public Integer quantity = 1;
}
