package com.shopingmall.domain.order.repository;

import com.shopingmall.domain.order.model.OrderCancellation;
import java.util.Optional;

/**
 * 주문 취소 저장소 (도메인 인터페이스)
 * 주문 취소 정보의 영속성 관리를 추상화한다.
 */
public interface OrderCancellationRepository {

    /**
     * 주문 취소 저장
     *
     * @param cancellation 저장할 주문 취소
     * @return 저장된 주문 취소
     */
    OrderCancellation save(OrderCancellation cancellation);

    /**
     * ID로 주문 취소 조회
     *
     * @param cancellationId 주문 취소 ID
     * @return 주문 취소 Optional
     */
    Optional<OrderCancellation> findById(Long cancellationId);

    /**
     * 주문 ID로 최신 취소 조회
     *
     * @param orderId 주문 ID
     * @return 주문 취소 Optional
     */
    Optional<OrderCancellation> findLatestByOrderId(Long orderId);
}
