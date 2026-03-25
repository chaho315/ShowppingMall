package com.shopingmall.interfaces.web.order;

import com.shopingmall.application.order.OrderApplicationService;
import com.shopingmall.application.order.OrderCancellationService;
import com.shopingmall.domain.order.model.Order;
import com.shopingmall.domain.order.model.item.OrderItem;
import com.shopingmall.domain.order.service.OrderDomainService;
import com.shopingmall.infrastructure.security.jwt.JwtPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Order", description = "주문 관련 API")
public class OrderController {

    private final OrderApplicationService orderApplicationService;
    private final OrderCancellationService orderCancellationService;

    @PostMapping
    @Operation(summary = "주문 생성", description = "새로운 주문을 생성합니다.")
    @SecurityRequirement(name = "Bearer Authentication")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "주문 생성 성공"),
            @ApiResponse(responseCode = "400", description = "입력 값 검증 실패"),
            @ApiResponse(responseCode = "401", description = "인증 실패")
    })
    public ResponseEntity<OrderResponse> createOrder(
            @AuthenticationPrincipal JwtPrincipal principal,
            @RequestBody CreateOrderRequest request
    ) {
        List<OrderDomainService.OrderLine> lines = request.items()
                .stream()
                .map(item -> new OrderDomainService.OrderLine(item.productId(), item.quantity()))
                .toList();

        Order order = orderApplicationService.createOrder(principal.memberId(), lines);
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderResponse.from(order));
    }

    @GetMapping("/my")
    @Operation(summary = "나의 주문 목록 조회", description = "사용자의 주문 목록을 조회합니다.")
    @SecurityRequirement(name = "Bearer Authentication")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "주문 목록 조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패")
    })
    public ResponseEntity<List<OrderResponse>> myOrders(@AuthenticationPrincipal JwtPrincipal principal) {
        List<OrderResponse> responses = orderApplicationService.getMyOrders(principal.memberId())
                .stream()
                .map(OrderResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    // ============ 주문 취소/환불 엔드포인트 ============

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "주문 취소 요청", description = "주문을 취소하고 환불을 요청합니다.")
    @SecurityRequirement(name = "Bearer Authentication")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "주문 취소 요청 성공"),
            @ApiResponse(responseCode = "400", description = "취소할 수 없는 상태의 주문"),
            @ApiResponse(responseCode = "401", description = "인증 실패")
    })
    public ResponseEntity<CancellationResponse> cancelOrder(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable Long orderId,
            @RequestBody CancelOrderRequest request
    ) {
        OrderCancellationService.OrderCancellationResult result = orderCancellationService.requestCancellation(
                orderId,
                request.reason()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CancellationResponse(
                        result.cancellationId(),
                        result.cancellationStatus(),
                        result.refundId(),
                        result.refundStatus()
                ));
    }

    @GetMapping("/{orderId}/cancellation-status")
    @Operation(summary = "취소 상태 조회", description = "주문의 취소 및 환불 상태를 조회합니다.")
    @SecurityRequirement(name = "Bearer Authentication")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "취소 상태 조회 성공"),
            @ApiResponse(responseCode = "400", description = "취소 요청을 찾을 수 없음"),
            @ApiResponse(responseCode = "401", description = "인증 실패")
    })
    public ResponseEntity<CancellationStatusResponse> getCancellationStatus(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable Long orderId
    ) {
        // 주문 ID로 최신 취소 요청을 찾아서 상태를 조회
        OrderCancellationService.OrderCancellationStatusResult result = 
                orderCancellationService.getCancellationStatusByOrderId(orderId);
        return ResponseEntity.ok(new CancellationStatusResponse(
                result.cancellationId(),
                result.orderId(),
                result.status(),
                result.reason(),
                result.requestedAt(),
                result.processedAt(),
                result.refundId(),
                result.refundStatus(),
                result.refundAmount()
        ));
    }

    public record CreateOrderRequest(List<CreateOrderItem> items) {
    }

    public record CreateOrderItem(Long productId, Integer quantity) {
    }

    public record OrderResponse(Long orderId, Long memberId, String status, Integer totalAmount, List<OrderItemResponse> items) {
        public static OrderResponse from(Order order) {
            List<OrderItemResponse> itemResponses = order.getItems().stream().map(OrderItemResponse::from).toList();
            return new OrderResponse(order.getId(), order.getMemberId(), order.getStatus().name(), order.getTotalAmount(), itemResponses);
        }
    }

    public record OrderItemResponse(Long productId, String productName, Integer orderPrice, Integer quantity) {
        public static OrderItemResponse from(OrderItem orderItem) {
            return new OrderItemResponse(
                    orderItem.getProductId(),
                    orderItem.getProductName(),
                    orderItem.getOrderPrice(),
                    orderItem.getQuantity()
            );
        }
    }

    public record CancelOrderRequest(String reason) {
    }

    public record CancellationResponse(
            Long cancellationId,
            String cancellationStatus,
            Long refundId,
            String refundStatus
    ) {}

    public record CancellationStatusResponse(
            Long cancellationId,
            Long orderId,
            String status,
            String reason,
            LocalDateTime requestedAt,
            LocalDateTime processedAt,
            Long refundId,
            String refundStatus,
            BigDecimal refundAmount
    ) {}
}
