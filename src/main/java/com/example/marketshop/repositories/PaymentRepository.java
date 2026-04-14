package com.example.marketshop.repositories;

import com.example.marketshop.models.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByStripePaymentId(String stripePaymentId);

    List<Payment> findByClientId(Long clientId);

    List<Payment> findByOrderId(Long orderId);

    List<Payment> findByStatus(String status);
}