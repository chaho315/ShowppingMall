package com.shopingmall.interfaces.order;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopingmall.application.order.OrderCancellationService;
import com.shopingmall.interfaces.web.order.OrderController;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@DisplayName("주문 취소/환불 엔드포인트 테스트")
@ExtendWith(MockitoExtension.class)
public class OrderCancellationControllerTest {

    private MockMvc mockMvc;

    @Mock
    private OrderCancellationService orderCancellationService;

    private ObjectMapper objectMapper;

    @BeforeEach
    public void setUp() {
        objectMapper = new ObjectMapper();
        // 실제 애플리케이션 서비스는 Mock으로 처리하기 위해 stub controller 사용
        mockMvc = MockMvcBuilders.standaloneSetup(createController())
                .build();
    }

    @Test
    @DisplayName("주문 취소 요청 성공 - 201 Created 응답")
    public void testCancelOrderSuccess() throws Exception {
        // Given: 취소 요청
        Long orderId = 1L;
        OrderController.CancelOrderRequest request = new OrderController.CancelOrderRequest(
                "상품이 마음에 들지 않습니다."
        );

        OrderCancellationService.OrderCancellationResult result = 
                new OrderCancellationService.OrderCancellationResult(
                        1L,
                        "APPROVED",
                        1L,
                        "PENDING"
                );

        when(orderCancellationService.requestCancellation(orderId, request.reason()))
                .thenReturn(result);

        // When & Then: 요청이 성공함
        mockMvc.perform(post("/api/orders/{orderId}/cancel", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cancellationId").value(1))
                .andExpect(jsonPath("$.cancellationStatus").value("APPROVED"))
                .andExpect(jsonPath("$.refundId").value(1))
                .andExpect(jsonPath("$.refundStatus").value("PENDING"));

        verify(orderCancellationService, times(1)).requestCancellation(orderId, request.reason());
    }

    @Test
    @DisplayName("취소 상태 조회 성공 - 200 OK 응답")
    public void testGetCancellationStatusSuccess() throws Exception {
        // Given: 상태 조회
        Long orderId = 1L;
        LocalDateTime now = LocalDateTime.now();

        OrderCancellationService.OrderCancellationStatusResult result = 
                new OrderCancellationService.OrderCancellationStatusResult(
                        1L,
                        orderId,
                        "APPROVED",
                        "상품이 마음에 들지 않습니다.",
                        now,
                        now.plusMinutes(5),
                        1L,
                        "PENDING",
                        BigDecimal.valueOf(50000)
                );

        when(orderCancellationService.getCancellationStatusByOrderId(orderId))
                .thenReturn(result);

        // When & Then: 요청이 성공함
        mockMvc.perform(get("/api/orders/{orderId}/cancellation-status", orderId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancellationId").value(1))
                .andExpect(jsonPath("$.orderId").value(orderId))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reason").value("상품이 마음에 들지 않습니다."))
                .andExpect(jsonPath("$.refundId").value(1))
                .andExpect(jsonPath("$.refundStatus").value("PENDING"));

        verify(orderCancellationService, times(1)).getCancellationStatusByOrderId(orderId);
    }

    @Test
    @DisplayName("취소 상태 조회 실패 - 존재하지 않는 취소 요청")
    public void testGetCancellationStatusNotFound() throws Exception {
        // Given: 존재하지 않는 취소
        Long orderId = 999L;

        when(orderCancellationService.getCancellationStatusByOrderId(orderId))
                .thenThrow(new IllegalArgumentException("취소 요청을 찾을 수 없습니다."));

        // When & Then: 400 에러 응답
        mockMvc.perform(get("/api/orders/{orderId}/cancellation-status", orderId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    // ============ 헬퍼 메서드 ============

    private OrderController createController() {
        return new OrderController(null, orderCancellationService);
    }
}
