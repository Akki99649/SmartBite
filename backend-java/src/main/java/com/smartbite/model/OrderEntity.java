package com.smartbite.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders", indexes = @Index(name = "idx_orders_user", columnList = "user_id"))
public class OrderEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true) public String orderCode;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id", nullable = false) public User user;
    @Column(nullable = false) public String status = "PLACED";
    @Column(nullable = false) public Double subtotal;
    @Column(nullable = false) public Double deliveryCharge;
    @Column(nullable = false) public Double discount;
    @Column(nullable = false) public Double total;
    public String couponCode;
    @Column(nullable = false) public String deliveryAddress;
    @Column(nullable = false) public LocalDateTime createdAt = LocalDateTime.now();
}
