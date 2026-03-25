package com.shopingmall.domain.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import com.shopingmall.domain.order.model.Order;
import com.shopingmall.domain.order.repository.OrderRepository;
import com.shopingmall.domain.product.model.Product;
import com.shopingmall.domain.product.service.ProductDomainService;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@DisplayName("OrderDomainService 단위 테스트")
@ExtendWith(MockitoExtension.class)
public class OrderDomainServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductDomainService productDomainService;

    private OrderDomainService orderDomainService;

    @BeforeEach
    public void setUp() {
        orderDomainService = new OrderDomainService(orderRepository, productDomainService);
    }

    // ============ createOrder 테스트 ============

    @Test
    @DisplayName("주문 생성 성공 - 정상적인 주문 항목으로 주문이 생성되고 저장된다")
    public void testCreateOrderSuccess() {
        // Given: 회원 ID와 주문 항목
        Long memberId = 1L;
        List<OrderDomainService.OrderLine> lines = Arrays.asList(
                new OrderDomainService.OrderLine(1L, 2),
                new OrderDomainService.OrderLine(2L, 1)
        );

        Product product1 = Product.create("티셔츠", 30000, 100);
        Product product2 = Product.create("팬츠", 60000, 50);

        when(productDomainService.processOrderItem(1L, 2))
                .thenReturn(setProductId(product1, 1L));
        when(productDomainService.processOrderItem(2L, 1))
                .thenReturn(setProductId(product2, 2L));

        Order savedOrder = Order.create(memberId);
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        // When: 주문 생성 요청
        Order result = orderDomainService.createOrder(memberId, lines);

        // Then: 주문이 저장되어야 함
        assertThat(result).isNotNull();
        assertThat(result.getMemberId()).isEqualTo(memberId);
        verify(orderRepository, times(1)).save(any(Order.class));
        verify(productDomainService, times(2)).processOrderItem(anyLong(), anyInt());
    }

    @Test
    @DisplayName("주문 생성 실패 - 회원 ID가 null이면 예외 발생(400)")
    public void testCreateOrderFailedNullMemberId() {
        // Given: 회원 ID가 null
        List<OrderDomainService.OrderLine> lines = Arrays.asList(
                new OrderDomainService.OrderLine(1L, 2)
        );

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> orderDomainService.createOrder(null, lines))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("주문 회원 정보가 없습니다");
    }

    @Test
    @DisplayName("주문 생성 실패 - 주문 항목이 비어있으면 예외 발생(400)")
    public void testCreateOrderFailedEmptyLines() {
        // When & Then: 빈 주문 항목 리스트로 요청
        assertThatThrownBy(() -> orderDomainService.createOrder(1L, Arrays.asList()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("주문 상품이 비어");
    }

    @Test
    @DisplayName("주문 생성 실패 - 주문 항목이 null이면 예외 발생(400)")
    public void testCreateOrderFailedNullLines() {
        // When & Then: null 리스트로 요청
        assertThatThrownBy(() -> orderDomainService.createOrder(1L, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("주문 상품이 비어");
    }

    @Test
    @DisplayName("주문 생성 실패 - 주문 수량이 0 이하이면 예외 발생(400)")
    public void testCreateOrderFailedInvalidQuantity() {
        // Given: 수량이 0인 주문 항목
        List<OrderDomainService.OrderLine> lines = Arrays.asList(
                new OrderDomainService.OrderLine(1L, 0)
        );

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> orderDomainService.createOrder(1L, lines))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("주문 수량은 1개 이상이어야");
    }

    @Test
    @DisplayName("주문 생성 실패 - 상품이 없으면 productDomainService에서 예외 발생(404)")
    public void testCreateOrderFailedProductNotFound() {
        // Given: 상품 조회 시 예외 발생
        List<OrderDomainService.OrderLine> lines = Arrays.asList(
                new OrderDomainService.OrderLine(999L, 1)
        );

        when(productDomainService.processOrderItem(999L, 1))
                .thenThrow(new NotFoundException("상품을 찾을 수 없습니다"));

        // When & Then: NotFoundException이 전파됨
        assertThatThrownBy(() -> orderDomainService.createOrder(1L, lines))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("상품을 찾을 수 없");
    }

    @Test
    @DisplayName("주문 생성 실패 - 재고 부족이면 BadRequestException 발생(400)")
    public void testCreateOrderFailedInsufficientStock() {
        // Given: 재고 부족 상황
        List<OrderDomainService.OrderLine> lines = Arrays.asList(
                new OrderDomainService.OrderLine(1L, 200)
        );

        when(productDomainService.processOrderItem(1L, 200))
                .thenThrow(new BadRequestException("재고가 부족합니다"));

        // When & Then: BadRequestException이 전파됨
        assertThatThrownBy(() -> orderDomainService.createOrder(1L, lines))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("재고가 부족");
    }

    // ============ getOrder 테스트 ============

    @Test
    @DisplayName("주문 조회 성공 - ID로 주문을 조회하면 주문 정보가 반환된다")
    public void testGetOrderSuccess() {
        // Given: 저장된 주문
        Long orderId = 1L;
        Order order = Order.create(1L);
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        // When: 주문 조회
        Order result = orderDomainService.getOrder(orderId);

        // Then: 주문이 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result.getMemberId()).isEqualTo(1L);
        verify(orderRepository, times(1)).findById(orderId);
    }

    @Test
    @DisplayName("주문 조회 실패 - 존재하지 않는 주문 ID로 조회하면 예외 발생(404)")
    public void testGetOrderNotFound() {
        // Given: 존재하지 않는 주문 ID
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> orderDomainService.getOrder(999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("주문 정보를 찾을 수 없");
    }

    // ============ getMyOrders 테스트 ============

    @Test
    @DisplayName("사용자 주문 목록 조회 성공 - 회원 ID로 주문 목록이 반환된다")
    public void testGetMyOrdersSuccess() {
        // Given: 회원의 주문 목록
        Long memberId = 1L;
        Order order1 = Order.create(memberId);
        Order order2 = Order.create(memberId);
        List<Order> orders = Arrays.asList(order1, order2);

        when(orderRepository.findByMemberId(memberId)).thenReturn(orders);

        // When: 주문 목록 조회
        List<Order> result = orderDomainService.getMyOrders(memberId);

        // Then: 주문 목록이 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        verify(orderRepository, times(1)).findByMemberId(memberId);
    }

    @Test
    @DisplayName("사용자 주문 목록 조회 성공 - 주문이 없으면 빈 리스트가 반환된다")
    public void testGetMyOrdersEmpty() {
        // Given: 주문이 없는 회원
        Long memberId = 1L;
        when(orderRepository.findByMemberId(memberId)).thenReturn(Arrays.asList());

        // When: 주문 목록 조회
        List<Order> result = orderDomainService.getMyOrders(memberId);

        // Then: 빈 리스트가 반환되어야 함
        assertThat(result).isEmpty();
    }

    // ============ markPaid 테스트 ============

    @Test
    @DisplayName("주문 결제 완료 처리 성공 - 주문 상태가 PAID로 변경된다")
    public void testMarkPaidSuccess() {
        // Given: 저장된 주문
        Long orderId = 1L;
        Order order = Order.create(1L);
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        // When: 결제 완료 처리
        orderDomainService.markPaid(orderId);

        // Then: 주문 상태가 변경되었을 것
        assertThat(order.getStatus().name()).isEqualTo("PAID");
        verify(orderRepository, times(1)).findById(orderId);
    }

    @Test
    @DisplayName("주문 결제 완료 처리 실패 - 존재하지 않는 주문이면 예외 발생(404)")
    public void testMarkPaidNotFound() {
        // Given: 존재하지 않는 주문
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> orderDomainService.markPaid(999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("주문 정보를 찾을 수 없");
    }

    // 헬퍼 메서드
    private Product setProductId(Product product, Long id) {
        try {
            var field = Product.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(product, id);
            return product;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
