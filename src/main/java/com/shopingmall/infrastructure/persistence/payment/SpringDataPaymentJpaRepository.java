package com.shopingmall.infrastructure.persistence.payment;

import com.shopingmall.domain.payment.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataPaymentJpaRepository extends JpaRepository<Payment, Long> {
}
