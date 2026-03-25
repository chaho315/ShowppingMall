package com.shopingmall.domain.order.model;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("OrderCancellation 엔티티 테스트")
public class OrderCancellationTest {

    @Test
    @DisplayName("주문 취소 생성 성공")
    public void testCreateOrderCancellation() {
        // Given: 취소 데이터
        Long orderId = 1L;
        String reason = "상품이 마음에 들지 않습니다.";

        // When: 취소 생성
        OrderCancellation cancellation = OrderCancellation.create(orderId, reason);

        // Then: 취소 정보가 올바르게 저장되어야 함
        assertThat(cancellation.getOrderId()).isEqualTo(orderId);
        assertThat(cancellation.getReason()).isEqualTo(reason);
        assertThat(cancellation.getStatus()).isEqualTo(CancellationStatus.REQUESTED);
        assertThat(cancellation.getRequestedAt()).isNotNull();
        assertThat(cancellation.getProcessedAt()).isNull();
        assertThat(cancellation.isProcessed()).isFalse();
    }

    @Test
    @DisplayName("주문 취소 승인 처리")
    public void testApproveCancellation() {
        // Given: REQUESTED 상태의 취소
        OrderCancellation cancellation = OrderCancellation.create(1L, "환불 요청");

        // When: 승인 처리
        cancellation.approve();

        // Then: 상태가 APPROVED로 변경됨
        assertThat(cancellation.getStatus()).isEqualTo(CancellationStatus.APPROVED);
        assertThat(cancellation.getProcessedAt()).isNotNull();
        assertThat(cancellation.isProcessed()).isFalse();
    }

    @Test
    @DisplayName("환불 완료 처리")
    public void testCompleteRefund() {
        // Given: APPROVED 상태의 취소
        OrderCancellation cancellation = OrderCancellation.create(1L, "환불 요청");
        cancellation.approve();

        // When: 환불 완료
        cancellation.completeRefund();

        // Then: 상태가 REFUNDED로 변경됨
        assertThat(cancellation.getStatus()).isEqualTo(CancellationStatus.REFUNDED);
        assertThat(cancellation.isProcessed()).isTrue();
    }

    @Test
    @DisplayName("취소 거부 처리")
    public void testRejectCancellation() {
        // Given: REQUESTED 상태의 취소
        OrderCancellation cancellation = OrderCancellation.create(1L, "환불 요청");

        // When: 거부 처리
        cancellation.reject();

        // Then: 상태가 REJECTED로 변경됨
        assertThat(cancellation.getStatus()).isEqualTo(CancellationStatus.REJECTED);
        assertThat(cancellation.isProcessed()).isTrue();
    }

    @Test
    @DisplayName("잘못된 상태에서 승인 처리 시 예외 발생")
    public void testApproveCancellationFailedInvalidState() {
        // Given: APPROVED 상태의 취소
        OrderCancellation cancellation = OrderCancellation.create(1L, "환불 요청");
        cancellation.approve();

        // When & Then: 예외 발생
        assertThatThrownBy(cancellation::approve)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("취소 요청 상태가 아닙니다");
    }
}
