package com.shopingmall.infrastructure.persistence.order;

import com.shopingmall.domain.order.model.OrderCancellation;
import com.shopingmall.domain.order.repository.OrderCancellationRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * 주문 취소 저장소 어댑터
 * 도메인 인터페이스를 Spring Data JPA로 구현한다.
 */
@Repository
public class JpaOrderCancellationRepository implements OrderCancellationRepository {

    private final SpringDataOrderCancellationJpaRepository springDataRepository;

    public JpaOrderCancellationRepository(
            SpringDataOrderCancellationJpaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public OrderCancellation save(OrderCancellation cancellation) {
        return springDataRepository.save(cancellation);
    }

    @Override
    public Optional<OrderCancellation> findById(Long cancellationId) {
        return springDataRepository.findById(cancellationId);
    }

    @Override
    public Optional<OrderCancellation> findLatestByOrderId(Long orderId) {
        return springDataRepository.findLatestByOrderId(orderId);
    }
}
