package com.smartbite.model;

import jakarta.persistence.*;

@Entity
@Table(name = "food_categories")
public class FoodCategory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true) public String name;
    public String emoji = "🍴";
}
