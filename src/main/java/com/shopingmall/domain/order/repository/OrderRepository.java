package com.shopingmall.domain.order.repository;

import com.shopingmall.domain.order.model.Order;
import java.util.List;
import java.util.Optional;

public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findById(Long orderId);

    List<Order> findByMemberId(Long memberId);
}
