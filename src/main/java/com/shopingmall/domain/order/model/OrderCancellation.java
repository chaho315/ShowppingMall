package com.shopingmall.domain.order.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 주문 취소 엔티티
 * 주문 취소 요청과 처리 상태를 관리한다.
 */
@Entity
@Table(name = "order_cancellations")
public class OrderCancellation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 주문 ID */
    @Column(nullable = false)
    private Long orderId;

    /** 취소 사유 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    /** 취소 상태 */
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private CancellationStatus status;

    /** 취소 요청 시간 */
    @Column(nullable = false)
    private LocalDateTime requestedAt;

    /** 취소 처리 시간 */
    @Column
    private LocalDateTime processedAt;

    public OrderCancellation() {}

    private OrderCancellation(Long orderId, String reason) {
        this.orderId = orderId;
        this.reason = reason;
        this.status = CancellationStatus.REQUESTED;
        this.requestedAt = LocalDateTime.now();
    }

    // ============ 팩토리 메서드 ============

    /**
     * 주문 취소 생성
     *
     * @param orderId 주문 ID
     * @param reason 취소 사유
     * @return 생성된 주문 취소
     */
    public static OrderCancellation create(Long orderId, String reason) {
        return new OrderCancellation(orderId, reason);
    }

    // ============ 비즈니스 로직 ============

    /**
     * 취소 승인 처리
     */
    public void approve() {
        if (this.status != CancellationStatus.REQUESTED) {
            throw new IllegalStateException("취소 요청 상태가 아닙니다.");
        }
        this.status = CancellationStatus.APPROVED;
        this.processedAt = LocalDateTime.now();
    }

    /**
     * 환불 완료 처리
     */
    public void completeRefund() {
        if (this.status != CancellationStatus.APPROVED) {
            throw new IllegalStateException("승인된 취소가 아닙니다.");
        }
        this.status = CancellationStatus.REFUNDED;
        this.processedAt = LocalDateTime.now();
    }

    /**
     * 취소 요청 거부 처리
     */
    public void reject() {
        if (this.status != CancellationStatus.REQUESTED) {
            throw new IllegalStateException("취소 요청 상태가 아닙니다.");
        }
        this.status = CancellationStatus.REJECTED;
        this.processedAt = LocalDateTime.now();
    }

    /**
     * 취소가 처리 완료되었는지 확인
     */
    public boolean isProcessed() {
        return this.status == CancellationStatus.REFUNDED || this.status == CancellationStatus.REJECTED;
    }

    // ============ Getter ============

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getReason() {
        return reason;
    }

    public CancellationStatus getStatus() {
        return status;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }
}
