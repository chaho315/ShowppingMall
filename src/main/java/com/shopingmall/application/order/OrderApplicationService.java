package com.shopingmall.application.order;

import com.shopingmall.domain.order.event.OrderCreatedEvent;
import com.shopingmall.domain.order.model.Order;
import com.shopingmall.domain.order.service.OrderDomainService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderApplicationService {

    private final OrderDomainService orderDomainService;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Transactional
    public Order createOrder(Long memberId, List<OrderDomainService.OrderLine> lines) {
        // 주문 생성 후 주문 생성 이벤트를 발행해 결제 도메인을 느슨하게 연결한다.
        Order order = orderDomainService.createOrder(memberId, lines);
        applicationEventPublisher.publishEvent(new OrderCreatedEvent(order.getId(), order.getMemberId(), order.getTotalAmount()));
        return order;
    }

    @Transactional(readOnly = true)
    public List<Order> getMyOrders(Long memberId) {
        // 인증된 사용자 본인 주문만 조회해 사용자별 주문 이력을 분리한다.
        return orderDomainService.getMyOrders(memberId);
    }
}
