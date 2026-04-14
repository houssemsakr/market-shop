package com.example.marketshop.repositories;

import com.example.marketshop.models.Products;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


public interface ProductsRepository extends JpaRepository<Products, Long> {
    List<Products> findByVendeurId(Long vendeurId);

    List<Products> findProductsByName(String name);
    List<Products> findByCategoryId(Long categoryId);

}
