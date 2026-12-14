package com.smartbite.model;

import jakarta.persistence.*;

@Entity
@Table(name = "restaurants")
public class Restaurant {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public String name;
    public String description;
    public String address;
    public String cuisine;
    public Double rating = 4.0;
    public Boolean available = true;
    public String deliveryInfo;
    public String emoji = "🍽️";
}
