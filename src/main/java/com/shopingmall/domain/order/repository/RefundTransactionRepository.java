package com.shopingmall.domain.order.repository;

import com.shopingmall.domain.order.model.RefundTransaction;
import java.util.Optional;

/**
 * 환불 거래 저장소 (도메인 인터페이스)
 * 환불 거래 정보의 영속성 관리를 추상화한다.
 */
public interface RefundTransactionRepository {

    /**
     * 환불 거래 저장
     *
     * @param refundTransaction 저장할 환불 거래
     * @return 저장된 환불 거래
     */
    RefundTransaction save(RefundTransaction refundTransaction);

    /**
     * ID로 환불 거래 조회
     *
     * @param refundId 환불 거래 ID
     * @return 환불 거래 Optional
     */
    Optional<RefundTransaction> findById(Long refundId);

    /**
     * 주문 취소 ID로 환불 거래 조회
     *
     * @param cancellationId 주문 취소 ID
     * @return 환불 거래 Optional
     */
    Optional<RefundTransaction> findByCancellationId(Long cancellationId);
}
