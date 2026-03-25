package com.shopingmall.application.order;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.shopingmall.domain.order.model.Order;
import com.shopingmall.domain.order.model.OrderCancellation;
import com.shopingmall.domain.order.model.RefundTransaction;
import com.shopingmall.domain.order.repository.OrderCancellationRepository;
import com.shopingmall.domain.order.repository.RefundTransactionRepository;
import com.shopingmall.domain.order.service.OrderDomainService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@DisplayName("주문 취소/환불 서비스 테스트")
@ExtendWith(MockitoExtension.class)
public class OrderCancellationServiceTest {

    @Mock
    private OrderDomainService orderDomainService;

    @Mock
    private OrderCancellationRepository orderCancellationRepository;

    @Mock
    private RefundTransactionRepository refundTransactionRepository;

    private OrderCancellationService orderCancellationService;

    @BeforeEach
    public void setUp() {
        orderCancellationService = new OrderCancellationService(
                orderDomainService,
                orderCancellationRepository,
                refundTransactionRepository
        );
    }

    @Test
    @DisplayName("주문 취소 요청 성공 - 취소와 환불 거래가 생성된다")
    public void testRequestCancellationSuccess() {
        // Given: 취소 가능한 주문
        Long orderId = 1L;
        String reason = "상품이 마음에 들지 않습니다.";
        
        Order order = createMockOrder(orderId);
        OrderCancellation cancellation = OrderCancellation.create(orderId, reason);
        setOrderCancellationId(cancellation, 1L);
        
        RefundTransaction refund = RefundTransaction.create(1L, BigDecimal.ZERO);
        setRefundTransactionId(refund, 1L);

        when(orderDomainService.cancelOrder(orderId, reason)).thenReturn(cancellation);
        when(orderCancellationRepository.save(any(OrderCancellation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(refundTransactionRepository.save(any(RefundTransaction.class)))
                .thenReturn(refund);

        // When: 취소 요청
        OrderCancellationService.OrderCancellationResult result = 
                orderCancellationService.requestCancellation(orderId, reason);

        // Then: 취소와 환불이 생성되어야 함
        assertThat(result).isNotNull();
        assertThat(result.cancellationId()).isEqualTo(1L);
        assertThat(result.refundId()).isEqualTo(1L);
        verify(orderDomainService, times(1)).cancelOrder(orderId, reason);
    }

    @Test
    @DisplayName("취소 상태 조회 성공")
    public void testGetCancellationStatusSuccess() {
        // Given: 취소 요청
        Long cancellationId = 1L;
        OrderCancellation cancellation = OrderCancellation.create(1L, "환불 요청");
        setOrderCancellationId(cancellation, cancellationId);
        cancellation.approve();
        
        RefundTransaction refund = RefundTransaction.create(cancellationId, BigDecimal.valueOf(50000));
        setRefundTransactionId(refund, 1L);

        when(orderDomainService.getCancellationStatus(cancellationId)).thenReturn(cancellation);
        when(refundTransactionRepository.findByCancellationId(cancellationId)).thenReturn(Optional.of(refund));

        // When: 상태 조회
        OrderCancellationService.OrderCancellationStatusResult result = 
                orderCancellationService.getCancellationStatus(cancellationId);

        // Then: 취소 정보가 조회되어야 함
        assertThat(result).isNotNull();
        assertThat(result.cancellationId()).isEqualTo(cancellationId);
        assertThat(result.status()).contains("APPROVED");
        assertThat(result.refundId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("주문 ID로 취소 상태 조회 성공")
    public void testGetCancellationStatusByOrderIdSuccess() {
        // Given: 주문별 최신 취소 요청
        Long orderId = 1L;
        Long cancellationId = 1L;
        OrderCancellation cancellation = OrderCancellation.create(orderId, "환불 요청");
        setOrderCancellationId(cancellation, cancellationId);
        
        RefundTransaction refund = RefundTransaction.create(cancellationId, BigDecimal.valueOf(50000));
        setRefundTransactionId(refund, 1L);

        when(orderCancellationRepository.findLatestByOrderId(orderId)).thenReturn(Optional.of(cancellation));
        when(refundTransactionRepository.findByCancellationId(cancellationId)).thenReturn(Optional.of(refund));

        // When: 주문 ID로 조회
        OrderCancellationService.OrderCancellationStatusResult result = 
                orderCancellationService.getCancellationStatusByOrderId(orderId);

        // Then: 취소 정보가 조회되어야 함
        assertThat(result).isNotNull();
        assertThat(result.orderId()).isEqualTo(orderId);
        assertThat(result.refundId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("환불 완료 처리")
    public void testCompleteRefundSuccess() {
        // Given: PENDING 상태의 환불
        Long refundId = 1L;
        Long cancellationId = 1L;
        
        RefundTransaction refund = RefundTransaction.create(cancellationId, BigDecimal.valueOf(50000));
        setRefundTransactionId(refund, refundId);
        
        OrderCancellation cancellation = OrderCancellation.create(1L, "환불 요청");
        setOrderCancellationId(cancellation, cancellationId);
        cancellation.approve();

        when(refundTransactionRepository.findById(refundId)).thenReturn(Optional.of(refund));
        when(orderCancellationRepository.findById(cancellationId)).thenReturn(Optional.of(cancellation));
        when(refundTransactionRepository.save(any(RefundTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(orderCancellationRepository.save(any(OrderCancellation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // When: 환불 완료
        orderCancellationService.completeRefund(refundId);

        // Then: 환불과 취소 상태가 변경되어야 함
        verify(refundTransactionRepository, times(1)).save(any(RefundTransaction.class));
        verify(orderCancellationRepository, times(1)).save(any(OrderCancellation.class));
    }

    // ============ 헬퍼 메서드 ============

    private Order createMockOrder(Long orderId) {
        Order order = Order.create(1L);
        try {
            var field = Order.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(order, orderId);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return order;
    }

    private void setOrderCancellationId(OrderCancellation cancellation, Long id) {
        try {
            var field = OrderCancellation.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(cancellation, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void setRefundTransactionId(RefundTransaction refund, Long id) {
        try {
            var field = RefundTransaction.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(refund, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
