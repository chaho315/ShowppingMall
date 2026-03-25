package com.shopingmall.domain.order.event;

public record OrderCreatedEvent(Long orderId, Long memberId, Integer totalAmount) {
}
