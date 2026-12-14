package com.smartbite.model;

import jakarta.persistence.*;

@Entity
@Table(name = "order_items", indexes = @Index(name = "idx_order_items_order", columnList = "order_id"))
public class OrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "order_id", nullable = false) public OrderEntity order;
    @ManyToOne(optional = false) @JoinColumn(name = "food_item_id", nullable = false) public FoodItem food;
    // snapshot of values at purchase time
    @Column(nullable = false) public String foodName;
    @Column(nullable = false) public Double price;
    @Column(nullable = false) public Integer quantity;
    public Double calories, protein, carbs, fat;
}
