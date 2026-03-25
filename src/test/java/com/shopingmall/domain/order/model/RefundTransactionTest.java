package com.shopingmall.domain.order.model;

import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("RefundTransaction 엔티티 테스트")
public class RefundTransactionTest {

    @Test
    @DisplayName("환불 거래 생성 성공")
    public void testCreateRefundTransaction() {
        // Given: 환불 데이터
        Long cancellationId = 1L;
        BigDecimal amount = new BigDecimal("50000.00");

        // When: 환불 거래 생성
        RefundTransaction refund = RefundTransaction.create(cancellationId, amount);

        // Then: 환불 거래 정보가 올바르게 저장되어야 함
        assertThat(refund.getCancellationId()).isEqualTo(cancellationId);
        assertThat(refund.getAmount()).isEqualTo(amount);
        assertThat(refund.getStatus()).isEqualTo(RefundTransaction.RefundStatus.PENDING);
        assertThat(refund.getProcessedAt()).isNull();
        assertThat(refund.isCompleted()).isFalse();
    }

    @Test
    @DisplayName("환불 완료 처리")
    public void testCompleteRefund() {
        // Given: PENDING 상태의 환불
        RefundTransaction refund = RefundTransaction.create(1L, BigDecimal.valueOf(50000));

        // When: 완료 처리
        refund.complete();

        // Then: 상태가 COMPLETED로 변경됨
        assertThat(refund.getStatus()).isEqualTo(RefundTransaction.RefundStatus.COMPLETED);
        assertThat(refund.getProcessedAt()).isNotNull();
        assertThat(refund.isCompleted()).isTrue();
    }

    @Test
    @DisplayName("환불 실패 처리")
    public void testFailRefund() {
        // Given: PENDING 상태의 환불
        RefundTransaction refund = RefundTransaction.create(1L, BigDecimal.valueOf(50000));

        // When: 실패 처리
        refund.fail("카드 한도 초과");

        // Then: 상태가 FAILED로 변경됨
        assertThat(refund.getStatus()).isEqualTo(RefundTransaction.RefundStatus.FAILED);
        assertThat(refund.getProcessedAt()).isNotNull();
        assertThat(refund.isCompleted()).isFalse();
    }

    @Test
    @DisplayName("잘못된 상태에서 완료 처리 시 예외 발생")
    public void testCompleteRefundFailedInvalidState() {
        // Given: COMPLETED 상태의 환불
        RefundTransaction refund = RefundTransaction.create(1L, BigDecimal.valueOf(50000));
        refund.complete();

        // When & Then: 예외 발생
        assertThatThrownBy(refund::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("대기 중인 환불이 아닙니다");
    }
}
