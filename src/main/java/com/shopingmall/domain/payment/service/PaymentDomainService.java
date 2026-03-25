package com.shopingmall.domain.payment.service;

import com.shopingmall.domain.payment.model.Payment;
import com.shopingmall.domain.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentDomainService {

    private final PaymentRepository paymentRepository;

    @Transactional
    public Payment processVirtualPayment(Long orderId, Long memberId, Integer amount) {
        // 실제 PG 연동 대신 가상 결제 성공 시나리오를 즉시 완료 처리해 주문 흐름을 검증할 수 있게 한다.
        Payment payment = Payment.complete(orderId, memberId, amount);
        return paymentRepository.save(payment);
    }
}
