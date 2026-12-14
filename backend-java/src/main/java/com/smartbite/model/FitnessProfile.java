package com.smartbite.model;

import jakarta.persistence.*;

@Entity
@Table(name = "fitness_profiles")
public class FitnessProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @OneToOne(optional = false) @JoinColumn(name = "user_id", nullable = false, unique = true) public User user;
    @Column(nullable = false) public Integer age;
    @Column(nullable = false) public Double heightCm;
    @Column(nullable = false) public Double weightKg;
    public String gender;
    @Column(nullable = false) public String activity;
    @Column(nullable = false) public String goal;
    @Column(nullable = false) public String preference;
    public String allergies;                 // comma separated: Milk,Peanuts,...
    public Integer calorieTarget;            // optional user overrides
    public Integer proteinTarget;
    public Integer carbTarget;
    public Integer fatTarget;
}
