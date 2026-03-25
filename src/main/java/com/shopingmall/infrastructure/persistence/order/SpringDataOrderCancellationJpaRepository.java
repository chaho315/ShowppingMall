package com.shopingmall.infrastructure.persistence.order;

import com.shopingmall.domain.order.model.OrderCancellation;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 주문 취소 Spring Data JPA 저장소
 */
public interface SpringDataOrderCancellationJpaRepository
        extends JpaRepository<OrderCancellation, Long> {

    /**
     * 주문 ID로 최신 취소 조회 (요청 시간 기준 내림차순)
     */
    @Query(
            value = "SELECT * FROM order_cancellations WHERE order_id = :orderId ORDER BY requested_at DESC LIMIT 1",
            nativeQuery = true
    )
    Optional<OrderCancellation> findLatestByOrderId(@Param("orderId") Long orderId);
}
