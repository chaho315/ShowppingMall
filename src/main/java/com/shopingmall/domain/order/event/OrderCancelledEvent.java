package com.shopingmall.domain.order.event;

import java.time.LocalDateTime;

/**
 * 주문 취소 도메인 이벤트
 * 주문이 취소될 때 발생하며, 이 이벤트를 통해 재고 복원 등의 연쇄 작업을 수행할 수 있다.
 */
public class OrderCancelledEvent {

    /** 주문 ID */
    private final Long orderId;

    /** 주문 취소 ID */
    private final Long cancellationId;

    /** 발생 시간 */
    private final LocalDateTime occurredAt;

    public OrderCancelledEvent(Long orderId, Long cancellationId) {
        this.orderId = orderId;
        this.cancellationId = cancellationId;
        this.occurredAt = LocalDateTime.now();
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getCancellationId() {
        return cancellationId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }
}
