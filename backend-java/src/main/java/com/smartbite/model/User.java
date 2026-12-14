package com.smartbite.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public String fullName;
    @Column(nullable = false, unique = true) public String email;
    public String phone;
    @JsonIgnore @Column(nullable = false) public String passwordHash;
    @Column(nullable = false) public String role;          // USER, FITNESS, ADMIN
    public String address;
    @Column(nullable = false) public LocalDateTime createdAt = LocalDateTime.now();
}
