package com.shopingmall.application.order;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.order.event.OrderCreatedEvent;
import com.shopingmall.domain.order.model.Order;
import com.shopingmall.domain.order.service.OrderDomainService;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@DisplayName("OrderApplicationService 단위 테스트")
@ExtendWith(MockitoExtension.class)
public class OrderApplicationServiceTest {

    @Mock
    private OrderDomainService orderDomainService;

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    private OrderApplicationService orderApplicationService;

    @BeforeEach
    public void setUp() {
        orderApplicationService = new OrderApplicationService(orderDomainService, applicationEventPublisher);
    }

    // ============ createOrder 테스트 ============

    @Test
    @DisplayName("주문 생성 성공 - 주문이 생성되고 OrderCreatedEvent 이벤트가 발행된다")
    public void testCreateOrderSuccess() {
        // Given: 주문 정보
        Long memberId = 1L;
        List<OrderDomainService.OrderLine> lines = Arrays.asList(
                new OrderDomainService.OrderLine(1L, 2),
                new OrderDomainService.OrderLine(2L, 1)
        );

        Order createdOrder = Order.create(memberId);
        createdOrder = setOrderId(createdOrder, 1L);
        createdOrder = setTotalAmount(createdOrder, 120000);

        when(orderDomainService.createOrder(memberId, lines)).thenReturn(createdOrder);
        doNothing().when(applicationEventPublisher).publishEvent(any(OrderCreatedEvent.class));

        // When: 주문 생성 요청
        Order result = orderApplicationService.createOrder(memberId, lines);

        // Then: 주문이 반환되고 이벤트가 발행되어야 함
        assertThat(result).isNotNull();
        assertThat(result.getMemberId()).isEqualTo(memberId);
        verify(orderDomainService, times(1)).createOrder(memberId, lines);

        // 이벤트가 발행되었는지 확인
        ArgumentCaptor<OrderCreatedEvent> eventCaptor = ArgumentCaptor.forClass(OrderCreatedEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());

        OrderCreatedEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.orderId()).isEqualTo(1L);
        assertThat(publishedEvent.memberId()).isEqualTo(memberId);
        assertThat(publishedEvent.totalAmount()).isEqualTo(120000);
    }

    @Test
    @DisplayName("주문 생성 실패 - 도메인 검증 실패 시 예외가 전파된다(400)")
    public void testCreateOrderFailedInvalidInput() {
        // Given: 유효하지 않은 주문 정보
        Long memberId = 1L;
        List<OrderDomainService.OrderLine> lines = Arrays.asList();

        when(orderDomainService.createOrder(memberId, lines))
                .thenThrow(new BadRequestException("주문 상품이 비어 있습니다"));

        // When & Then: BadRequestException이 전파됨
        assertThatThrownBy(() -> orderApplicationService.createOrder(memberId, lines))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("주문 상품이 비어");

        // 이벤트는 발행되지 않아야 함
        verify(applicationEventPublisher, never()).publishEvent(any(OrderCreatedEvent.class));
    }

    @Test
    @DisplayName("주문 생성 실패 - 상품이 없으면 도메인 예외가 전파된다(404)")
    public void testCreateOrderFailedProductNotFound() {
        // Given: 존재하지 않는 상품
        Long memberId = 1L;
        List<OrderDomainService.OrderLine> lines = Arrays.asList(
                new OrderDomainService.OrderLine(999L, 1)
        );

        when(orderDomainService.createOrder(memberId, lines))
                .thenThrow(new BadRequestException("상품을 찾을 수 없습니다"));

        // When & Then: BadRequestException이 전파됨
        assertThatThrownBy(() -> orderApplicationService.createOrder(memberId, lines))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("상품을 찾을 수 없");

        // 이벤트는 발행되지 않아야 함
        verify(applicationEventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("주문 생성 실패 - 재고 부족이면 도메인 예외가 전파된다(400)")
    public void testCreateOrderFailedInsufficientStock() {
        // Given: 재고 부족
        Long memberId = 1L;
        List<OrderDomainService.OrderLine> lines = Arrays.asList(
                new OrderDomainService.OrderLine(1L, 1000)
        );

        when(orderDomainService.createOrder(memberId, lines))
                .thenThrow(new BadRequestException("재고가 부족합니다"));

        // When & Then: BadRequestException이 전파됨
        assertThatThrownBy(() -> orderApplicationService.createOrder(memberId, lines))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("재고가 부족");

        // 이벤트는 발행되지 않아야 함
        verify(applicationEventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("주문 생성 실패 - null 회원 ID는 도메인 예외가 전파된다(400)")
    public void testCreateOrderFailedNullMemberId() {
        // Given: null 회원 ID
        List<OrderDomainService.OrderLine> lines = Arrays.asList(
                new OrderDomainService.OrderLine(1L, 1)
        );

        when(orderDomainService.createOrder(null, lines))
                .thenThrow(new BadRequestException("주문 회원 정보가 없습니다"));

        // When & Then: BadRequestException이 전파됨
        assertThatThrownBy(() -> orderApplicationService.createOrder(null, lines))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("주문 회원 정보가 없");

        // 이벤트는 발행되지 않아야 함
        verify(applicationEventPublisher, never()).publishEvent(any());
    }

    // ============ getMyOrders 테스트 ============

    @Test
    @DisplayName("사용자 주문 목록 조회 성공 - 회원의 주문 목록이 반환된다")
    public void testGetMyOrdersSuccess() {
        // Given: 회원 ID와 주문 목록
        Long memberId = 1L;
        Order order1 = Order.create(memberId);
        Order order2 = Order.create(memberId);
        List<Order> orders = Arrays.asList(order1, order2);

        when(orderDomainService.getMyOrders(memberId)).thenReturn(orders);

        // When: 주문 목록 조회
        List<Order> result = orderApplicationService.getMyOrders(memberId);

        // Then: 주문 목록이 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        verify(orderDomainService, times(1)).getMyOrders(memberId);
    }

    @Test
    @DisplayName("사용자 주문 목록 조회 성공 - 주문이 없으면 빈 리스트가 반환된다")
    public void testGetMyOrdersEmpty() {
        // Given: 주문이 없는 회원
        Long memberId = 1L;
        when(orderDomainService.getMyOrders(memberId)).thenReturn(Arrays.asList());

        // When: 주문 목록 조회
        List<Order> result = orderApplicationService.getMyOrders(memberId);

        // Then: 빈 리스트가 반환되어야 함
        assertThat(result).isEmpty();
        verify(orderDomainService, times(1)).getMyOrders(memberId);
    }

    @Test
    @DisplayName("사용자 주문 목록 조회 성공 - 여러 주문이 있을 때 모두 반환된다")
    public void testGetMyOrdersMultiple() {
        // Given: 여러 주문
        Long memberId = 1L;
        Order order1 = Order.create(memberId);
        Order order2 = Order.create(memberId);
        Order order3 = Order.create(memberId);
        List<Order> orders = Arrays.asList(order1, order2, order3);

        when(orderDomainService.getMyOrders(memberId)).thenReturn(orders);

        // When: 주문 목록 조회
        List<Order> result = orderApplicationService.getMyOrders(memberId);

        // Then: 모든 주문이 반환되어야 함
        assertThat(result).hasSize(3);
        verify(orderDomainService, times(1)).getMyOrders(memberId);
    }

    @Test
    @DisplayName("사용자 주문 목록 조회 - 다른 회원의 주문은 조회되지 않는다")
    public void testGetMyOrdersIsolation() {
        // Given: 서로 다른 회원
        Long memberId1 = 1L;
        Long memberId2 = 2L;

        Order order1 = Order.create(memberId1);
        List<Order> orders1 = Arrays.asList(order1);

        when(orderDomainService.getMyOrders(memberId1)).thenReturn(orders1);
        when(orderDomainService.getMyOrders(memberId2)).thenReturn(Arrays.asList());

        // When: 각 회원의 주문 목록 조회
        List<Order> result1 = orderApplicationService.getMyOrders(memberId1);
        List<Order> result2 = orderApplicationService.getMyOrders(memberId2);

        // Then: 각 회원의 주문만 반환되어야 함
        assertThat(result1).hasSize(1);
        assertThat(result2).isEmpty();
    }

    // 헬퍼 메서드
    private Order setOrderId(Order order, Long id) {
        try {
            var field = Order.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(order, id);
            return order;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Order setTotalAmount(Order order, Integer amount) {
        try {
            var field = Order.class.getDeclaredField("totalAmount");
            field.setAccessible(true);
            field.set(order, amount);
            return order;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
