package com.shopingmall.infrastructure.persistence.order;

import com.shopingmall.domain.order.model.RefundTransaction;
import com.shopingmall.domain.order.repository.RefundTransactionRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * 환불 거래 저장소 어댑터
 * 도메인 인터페이스를 Spring Data JPA로 구현한다.
 */
@Repository
public class JpaRefundTransactionRepository implements RefundTransactionRepository {

    private final SpringDataRefundTransactionJpaRepository springDataRepository;

    public JpaRefundTransactionRepository(
            SpringDataRefundTransactionJpaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public RefundTransaction save(RefundTransaction refundTransaction) {
        return springDataRepository.save(refundTransaction);
    }

    @Override
    public Optional<RefundTransaction> findById(Long refundId) {
        return springDataRepository.findById(refundId);
    }

    @Override
    public Optional<RefundTransaction> findByCancellationId(Long cancellationId) {
        return springDataRepository.findByCancellationId(cancellationId);
    }
}
