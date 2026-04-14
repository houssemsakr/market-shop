package com.example.marketshop.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private String stripePaymentId;
    private Double amount;
    private String currency;
    private String status; // succeeded, pending, failed
    private String paymentMethod; // card, paypal, etc.

    @ManyToOne
    @JoinColumn(name = "order_id")
    private _Order order;

    @ManyToOne
    @JoinColumn(name = "client_id")
    private Client client;

    private LocalDateTime paymentDate;
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}