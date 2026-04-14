// OrderResponseDTO.java
package com.example.marketshop.response;

import lombok.Data;

import java.util.List;

@Data
public class OrderResponseDTO {
    private Long id;
    private String city;
    private String neighborhood;
    private String post;
    private String status;
    private Long clientId;
    private List<OrderItemDTO> items;
    private Double totalAmount;

    @Data
    public static class OrderItemDTO {
        private Long productId;
        private String productName;
        private Double unitPrice;
        private Integer quantity;
        private Double subtotal;
    }
}