package com.smartbite.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** No card numbers / CVV are ever stored. ONLINE_TEST payments are simulated. */
@Entity
@Table(name = "payments")
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @OneToOne(optional = false) @JoinColumn(name = "order_id", nullable = false, unique = true) public OrderEntity order;
    @Column(nullable = false) public Double amount;
    @Column(nullable = false) public String method;          // COD, ONLINE_TEST
    @Column(nullable = false, unique = true) public String transactionRef;
    @Column(nullable = false) public String status;          // PENDING, SUCCESS, REFUNDED
    @Column(nullable = false) public LocalDateTime paidAt = LocalDateTime.now();
}
