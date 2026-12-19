package com.service.web.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.service.web.payment.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByBookingId(Long bookingId);

    Optional<Payment> findByStripeSessionId(String stripeSessionId);
}
