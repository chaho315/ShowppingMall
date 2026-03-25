package com.shopingmall.application.payment;

import com.shopingmall.domain.order.event.OrderCreatedEvent;
import com.shopingmall.domain.order.service.OrderDomainService;
import com.shopingmall.domain.payment.service.PaymentDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class PaymentApplicationService {

    private final PaymentDomainService paymentDomainService;
    private final OrderDomainService orderDomainService;

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void onOrderCreated(OrderCreatedEvent event) {
        // 주문 생성 트랜잭션이 커밋되기 전에 결제 완료와 주문 상태 변경을 묶어 데이터 일관성을 확보한다.
        paymentDomainService.processVirtualPayment(event.orderId(), event.memberId(), event.totalAmount());
        orderDomainService.markPaid(event.orderId());
    }
}
