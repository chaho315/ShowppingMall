package com.shopingmall.domain.order.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 환불 거래 엔티티
 * 주문 취소에 따른 환불 거래를 관리한다.
 */
@Entity
@Table(name = "refund_transactions")
public class RefundTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 주문 취소 ID */
    @Column(nullable = false)
    private Long cancellationId;

    /** 환불 금액 */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /** 환불 상태 */
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private RefundStatus status;

    /** 환불 처리 시간 */
    @Column
    private LocalDateTime processedAt;

    public RefundTransaction() {}

    private RefundTransaction(Long cancellationId, BigDecimal amount) {
        this.cancellationId = cancellationId;
        this.amount = amount;
        this.status = RefundStatus.PENDING;
    }

    // ============ 팩토리 메서드 ============

    /**
     * 환불 거래 생성
     *
     * @param cancellationId 주문 취소 ID
     * @param amount 환불 금액
     * @return 생성된 환불 거래
     */
    public static RefundTransaction create(Long cancellationId, BigDecimal amount) {
        return new RefundTransaction(cancellationId, amount);
    }

    // ============ 비즈니스 로직 ============

    /**
     * 환불 완료 처리
     */
    public void complete() {
        if (this.status != RefundStatus.PENDING) {
            throw new IllegalStateException("대기 중인 환불이 아닙니다.");
        }
        this.status = RefundStatus.COMPLETED;
        this.processedAt = LocalDateTime.now();
    }

    /**
     * 환불 실패 처리
     */
    public void fail(String reason) {
        if (this.status != RefundStatus.PENDING) {
            throw new IllegalStateException("대기 중인 환불이 아닙니다.");
        }
        this.status = RefundStatus.FAILED;
        this.processedAt = LocalDateTime.now();
    }

    /**
     * 환불이 완료되었는지 확인
     */
    public boolean isCompleted() {
        return this.status == RefundStatus.COMPLETED;
    }

    // ============ Getter ============

    public Long getId() {
        return id;
    }

    public Long getCancellationId() {
        return cancellationId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public RefundStatus getStatus() {
        return status;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    /**
     * 환불 상태
     */
    public enum RefundStatus {
        /** 환불 대기 */
        PENDING,
        
        /** 환불 완료 */
        COMPLETED,
        
        /** 환불 실패 */
        FAILED
    }
}
