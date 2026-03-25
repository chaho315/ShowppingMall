package com.shopingmall.infrastructure.persistence.order;

import com.shopingmall.domain.order.model.Order;
import com.shopingmall.domain.order.repository.OrderRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaOrderRepository implements OrderRepository {

    private final SpringDataOrderJpaRepository springDataOrderJpaRepository;

    @Override
    public Order save(Order order) {
        return springDataOrderJpaRepository.save(order);
    }

    @Override
    public Optional<Order> findById(Long orderId) {
        return springDataOrderJpaRepository.findById(orderId);
    }

    @Override
    public List<Order> findByMemberId(Long memberId) {
        return springDataOrderJpaRepository.findByMemberId(memberId);
    }
}
