package com.shopingmall.infrastructure.persistence.payment;

import com.shopingmall.domain.payment.model.Payment;
import com.shopingmall.domain.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaPaymentRepository implements PaymentRepository {

    private final SpringDataPaymentJpaRepository springDataPaymentJpaRepository;

    @Override
    public Payment save(Payment payment) {
        return springDataPaymentJpaRepository.save(payment);
    }
}
