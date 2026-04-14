package com.example.marketshop.request;

import lombok.Data;

@Data
public class ProductDTO {
    private Long id;
    private String name;
    private String description;
    private Double price;
    private Boolean inStock;
    private String image;
    private CategoryDTO category;
    private VendeurDTO vendeur;



    @Data
    public static class CategoryDTO {
        private Long id;
        private String name;
        private String description;
        private String image;
    }

    @Data
    public static class VendeurDTO {
        private Long id;
        private String fullName;
        private String email;
    }
}