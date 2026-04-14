package com.example.marketshop.repositories;

import com.example.marketshop.models._Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface _OrderRepository extends JpaRepository<_Order, Long> {

    List<_Order> findByStatusIn(List<String> status);
}