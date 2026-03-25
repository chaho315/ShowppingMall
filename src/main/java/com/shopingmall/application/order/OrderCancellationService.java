package com.shopingmall.application.order;

import com.shopingmall.domain.order.model.OrderCancellation;
import com.shopingmall.domain.order.model.RefundTransaction;
import com.shopingmall.domain.order.model.RefundTransaction.RefundStatus;
import com.shopingmall.domain.order.repository.OrderCancellationRepository;
import com.shopingmall.domain.order.repository.RefundTransactionRepository;
import com.shopingmall.domain.order.service.OrderDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

/**
 * 주문 취소/환불 애플리케이션 서비스
 * 주문 도메인 서비스와 저장소를 조율하여 취소와 환불의 유스케이스를 구현한다.
 */
@Service
@RequiredArgsConstructor
public class OrderCancellationService {

    private final OrderDomainService orderDomainService;
    private final OrderCancellationRepository orderCancellationRepository;
    private final RefundTransactionRepository refundTransactionRepository;

    @Transactional
    public OrderCancellationResult requestCancellation(Long orderId, String reason) {
        // 주문 취소를 요청한다. 도메인 서비스가 검증을 수행한다.
        OrderCancellation cancellation = orderDomainService.cancelOrder(orderId, reason);

        // 환불 거래를 생성한다. (실제 환불은 별도 결제 시스템과 통합되어야 함)
        // 임시로 PENDING 상태로 생성하고, 향후 실제 결제 시스템과 연동 시 COMPLETED로 변경됨
        RefundTransaction refund = RefundTransaction.create(
                cancellation.getId(),
                BigDecimal.ZERO  // 실제 구현에서는 주문 총액을 전달받아야 함
        );
        RefundTransaction savedRefund = refundTransactionRepository.save(refund);

        // 취소 승인 처리
        cancellation.approve();
        orderCancellationRepository.save(cancellation);

        return new OrderCancellationResult(
                cancellation.getId(),
                cancellation.getStatus().toString(),
                savedRefund.getId(),
                savedRefund.getStatus().toString()
        );
    }

    @Transactional(readOnly = true)
    public OrderCancellationStatusResult getCancellationStatus(Long cancellationId) {
        // 취소 상태 조회
        OrderCancellation cancellation = orderDomainService.getCancellationStatus(cancellationId);
        
        // 환불 거래 조회
        RefundTransaction refund = refundTransactionRepository.findByCancellationId(cancellationId)
                .orElse(null);

        return new OrderCancellationStatusResult(
                cancellation.getId(),
                cancellation.getOrderId(),
                cancellation.getStatus().toString(),
                cancellation.getReason(),
                cancellation.getRequestedAt(),
                cancellation.getProcessedAt(),
                refund != null ? refund.getId() : null,
                refund != null ? refund.getStatus().toString() : null,
                refund != null ? refund.getAmount() : null
        );
    }

    @Transactional(readOnly = true)
    public OrderCancellationStatusResult getCancellationStatusByOrderId(Long orderId) {
        // 주문 ID로 최신 취소 요청 조회
        OrderCancellation cancellation = orderCancellationRepository.findLatestByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("취소 요청을 찾을 수 없습니다."));
        
        // 환불 거래 조회
        RefundTransaction refund = refundTransactionRepository.findByCancellationId(cancellation.getId())
                .orElse(null);

        return new OrderCancellationStatusResult(
                cancellation.getId(),
                cancellation.getOrderId(),
                cancellation.getStatus().toString(),
                cancellation.getReason(),
                cancellation.getRequestedAt(),
                cancellation.getProcessedAt(),
                refund != null ? refund.getId() : null,
                refund != null ? refund.getStatus().toString() : null,
                refund != null ? refund.getAmount() : null
        );
    }

    @Transactional
    public void completeRefund(Long refundId) {
        // 환불을 완료한다. (결제 시스템에서 호출될 것으로 예상)
        RefundTransaction refund = refundTransactionRepository.findById(refundId)
                .orElseThrow(() -> new IllegalArgumentException("환불 거래를 찾을 수 없습니다."));

        refund.complete();
        refundTransactionRepository.save(refund);

        // 취소 상태도 REFUNDED로 변경
        OrderCancellation cancellation = orderCancellationRepository.findById(refund.getCancellationId())
                .orElseThrow(() -> new IllegalArgumentException("취소 요청을 찾을 수 없습니다."));
        
        cancellation.completeRefund();
        orderCancellationRepository.save(cancellation);
    }

    // ============ Result Records ============

    public record OrderCancellationResult(
            Long cancellationId,
            String cancellationStatus,
            Long refundId,
            String refundStatus
    ) {}

    public record OrderCancellationStatusResult(
            Long cancellationId,
            Long orderId,
            String status,
            String reason,
            java.time.LocalDateTime requestedAt,
            java.time.LocalDateTime processedAt,
            Long refundId,
            String refundStatus,
            java.math.BigDecimal refundAmount
    ) {}
}
