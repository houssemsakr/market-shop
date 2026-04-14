package com.example.marketshop.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class _Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String city;
    private String neighborhood;
    private String post;
    private String status = "en_attente"; // en_attente, payée, expédiée, livrée, annulée, remboursée
    @ManyToOne
    private Client client;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OrderItem> orderItems = new ArrayList<>();

    public Double getTotalAmount() {
        return orderItems.stream()
                .mapToDouble(OrderItem::getSubtotal)
                .sum();
    }

    public void addProduct(Products product, Integer quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Le produit ne peut pas être null");
        }
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("La quantité doit être positive");
        }

        OrderItem orderItem = new OrderItem();
        orderItem.setProduct(product);
        orderItem.setQuantity(quantity);
        orderItem.setUnitPrice(product.getPrice());
        orderItem.setOrder(this);

        if (this.orderItems == null) {
            this.orderItems = new ArrayList<>();
        }
        this.orderItems.add(orderItem);
    }

    public _Order(Client client, String city, String neighborhood, String post) {
        this.client = client;
        this.city = city;
        this.neighborhood = neighborhood;
        this.post = post;
        this.status = "en_attente";
        this.orderItems = new ArrayList<>();
    }

}