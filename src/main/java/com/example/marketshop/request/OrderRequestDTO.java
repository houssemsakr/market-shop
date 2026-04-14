package com.example.marketshop.request;
// OrderRequestDTO.java

import lombok.Data;

import java.util.List;

@Data
public class OrderRequestDTO {
    private String city;
    private String neighborhood;
    private String post;
    private Long clientId;
    private String status;
    private List<OrderItemDTO> items;

    @Data
    public static class OrderItemDTO {
        private Long productId;
        private Integer quantity;
    }
}