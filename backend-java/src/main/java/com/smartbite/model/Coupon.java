package com.smartbite.model;

import jakarta.persistence.*;

@Entity
@Table(name = "coupons")
public class Coupon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true) public String code;
    public Integer percent = 0;
    public Double flatAmount = 0.0;
    public Double minOrder = 0.0;
    public Boolean active = true;
}
