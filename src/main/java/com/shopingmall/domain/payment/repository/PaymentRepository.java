package com.shopingmall.domain.payment.repository;

import com.shopingmall.domain.payment.model.Payment;

public interface PaymentRepository {

    Payment save(Payment payment);
}
