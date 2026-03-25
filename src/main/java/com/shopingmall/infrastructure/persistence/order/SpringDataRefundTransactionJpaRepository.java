package com.shopingmall.infrastructure.persistence.order;

import com.shopingmall.domain.order.model.RefundTransaction;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 환불 거래 Spring Data JPA 저장소
 */
public interface SpringDataRefundTransactionJpaRepository
        extends JpaRepository<RefundTransaction, Long> {

    /**
     * 주문 취소 ID로 환불 거래 조회
     */
    Optional<RefundTransaction> findByCancellationId(Long cancellationId);
}
