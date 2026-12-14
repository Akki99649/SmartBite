package com.smartbite.model;

import jakarta.persistence.*;

@Entity
@Table(name = "food_items", indexes = {
        @Index(name = "idx_food_restaurant", columnList = "restaurant_id"),
        @Index(name = "idx_food_category", columnList = "category_id")})
public class FoodItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public String name;
    @ManyToOne(optional = false) @JoinColumn(name = "restaurant_id", nullable = false) public Restaurant restaurant;
    @ManyToOne(optional = false) @JoinColumn(name = "category_id", nullable = false) public FoodCategory category;
    public String description;
    public String emoji = "🍲";
    @Column(nullable = false) public Double price;
    public String ingredients;               // comma separated
    public Double calories = 0.0;
    public Double protein = 0.0;
    public Double carbs = 0.0;
    public Double fat = 0.0;
    public String allergens;                 // comma separated: Milk,Peanuts,Tree nuts,Soy,Gluten,Eggs
    @Column(nullable = false) public String foodType = "VEG";   // VEG, NON_VEG, VEGAN, EGG
    public Boolean available = true;
}
