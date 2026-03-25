package com.shopingmall.domain.order.service;

import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import com.shopingmall.domain.order.event.OrderCancelledEvent;
import com.shopingmall.domain.order.model.Order;
import com.shopingmall.domain.order.model.OrderCancellation;
import com.shopingmall.domain.order.model.item.OrderItem;
import com.shopingmall.domain.order.repository.OrderCancellationRepository;
import com.shopingmall.domain.order.repository.OrderRepository;
import com.shopingmall.domain.product.model.Product;
import com.shopingmall.domain.product.service.ProductDomainService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderDomainService {

    private final OrderRepository orderRepository;
    private final ProductDomainService productDomainService;
    private final OrderCancellationRepository orderCancellationRepository;
    private final List<OrderCancelledEventListener> orderCancelledEventListeners = new ArrayList<>();

    @Transactional
    public Order createOrder(Long memberId, List<OrderLine> lines) {
        // 주문 생성 시 수량/상품 존재/재고를 선검증한 뒤 주문 항목을 구성해 총액을 계산한다.
        if (memberId == null) {
            throw new BadRequestException("주문 회원 정보가 없습니다.");
        }
        if (lines == null || lines.isEmpty()) {
            throw new BadRequestException("주문 상품이 비어 있습니다.");
        }

        Order order = Order.create(memberId);

        for (OrderLine line : lines) {
            if (line.quantity() == null || line.quantity() <= 0) {
                throw new BadRequestException("주문 수량은 1개 이상이어야 합니다.");
            }

            Product product = productDomainService.processOrderItem(line.productId(), line.quantity());
            OrderItem item = OrderItem.create(product.getId(), product.getName(), product.getPrice(), line.quantity());
            order.addItem(item);
        }

        return orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public Order getOrder(Long orderId) {
        // 주문 상세 조회는 ID로 단건 조회하며 없을 경우 명확한 404 예외를 반환한다.
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("주문 정보를 찾을 수 없습니다."));
    }

    @Transactional(readOnly = true)
    public List<Order> getMyOrders(Long memberId) {
        // 사용자 마이페이지 조회를 위해 회원 ID 기준 주문 목록을 반환한다.
        return orderRepository.findByMemberId(memberId);
    }

    @Transactional
    public void markPaid(Long orderId) {
        // 결제 완료 이벤트를 받은 후 주문 상태를 CREATED에서 PAID로 갱신해 상태 일관성을 맞춘다.
        Order order = getOrder(orderId);
        order.markPaid();
    }

    // ============ 주문 취소 ============

    @Transactional
    public OrderCancellation cancelOrder(Long orderId, String reason) {
        // 주문 조회
        Order order = getOrder(orderId);

        // 주문이 취소 가능한 상태인지 확인 (결제 완료 상태이어야 함)
        if (!order.isCancellable()) {
            throw new BadRequestException("취소할 수 없는 주문입니다. (상태: " + order.getStatus() + ")");
        }

        // 주문 생성 후 7일 이내인지 확인 (주문 생성 후 최대 7일 이내만 취소 가능)
        LocalDateTime cancelDeadline = order.getCreatedAt().plusDays(7);
        if (LocalDateTime.now().isAfter(cancelDeadline)) {
            throw new BadRequestException("주문 생성 후 7일이 지나 취소할 수 없습니다.");
        }

        // 주문 취소 요청 생성
        OrderCancellation cancellation = OrderCancellation.create(orderId, reason);
        OrderCancellation savedCancellation = orderCancellationRepository.save(cancellation);

        // 주문 상태를 CANCELLED로 변경
        order.markCancelled();

        // 도메인 이벤트 발행 (재고 복원 등)
        publishOrderCancelledEvent(new OrderCancelledEvent(orderId, savedCancellation.getId()));

        return savedCancellation;
    }

    @Transactional(readOnly = true)
    public OrderCancellation getCancellationStatus(Long cancellationId) {
        // 취소 상태 조회
        return orderCancellationRepository.findById(cancellationId)
                .orElseThrow(() -> new NotFoundException("취소 요청을 찾을 수 없습니다."));
    }

    private void publishOrderCancelledEvent(OrderCancelledEvent event) {
        // 도메인 이벤트를 등록된 리스너들에게 발행한다.
        for (OrderCancelledEventListener listener : orderCancelledEventListeners) {
            listener.handle(event);
        }
    }

    public void addEventListener(OrderCancelledEventListener listener) {
        orderCancelledEventListeners.add(listener);
    }

    /**
     * 주문 취소 도메인 이벤트 리스너 인터페이스
     * 주문이 취소될 때 수행할 작업들을 정의한다 (예: 재고 복원).
     */
    public interface OrderCancelledEventListener {
        void handle(OrderCancelledEvent event);
    }

    public record OrderLine(Long productId, Integer quantity) {
    }
}
