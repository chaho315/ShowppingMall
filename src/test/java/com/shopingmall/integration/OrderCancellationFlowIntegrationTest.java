package com.shopingmall.integration;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopingmall.interfaces.web.auth.AuthController;
import com.shopingmall.interfaces.web.order.OrderController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("E2E 통합 테스트 - 주문 취소/환불 플로우")
public class OrderCancellationFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String accessToken;
    private String refreshToken;

    @BeforeEach
    public void setUp() throws Exception {
        // Given: 회원가입 및 로그인
        AuthController.SignupRequest signupRequest = new AuthController.SignupRequest(
                "canceluser",
                "Password456!",
                "취소테스트",
                "cancel@test.com",
                "010-9876-5432"
        );

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupRequest)))
                .andExpect(status().isCreated());

        // When: 로그인
        AuthController.LoginRequest loginRequest = new AuthController.LoginRequest(
                "canceluser",
                "Password456!"
        );

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        String loginResponse = loginResult.getResponse().getContentAsString();
        accessToken = objectMapper.readTree(loginResponse).get("accessToken").asText();
        refreshToken = objectMapper.readTree(loginResponse).get("refreshToken").asText();
    }

    @Test
    @DisplayName("주문 취소 플로우: 주문 생성 → 결제 완료 → 취소 요청 → 상태 조회")
    public void testOrderCancellationFlow() throws Exception {
        // Given: 주문 생성
        OrderController.CreateOrderRequest createOrderRequest = new OrderController.CreateOrderRequest(
                java.util.List.of(
                        new OrderController.CreateOrderItem(1L, 1)
                )
        );

        MvcResult createOrderResult = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createOrderRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        String createOrderResponse = createOrderResult.getResponse().getContentAsString();
        Long orderId = objectMapper.readTree(createOrderResponse).get("orderId").asLong();

        // When: 주문 취소 요청
        OrderController.CancelOrderRequest cancelRequest = new OrderController.CancelOrderRequest(
                "상품이 마음에 들지 않습니다."
        );

        MvcResult cancelResult = mockMvc.perform(post("/api/orders/{orderId}/cancel", orderId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cancelRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        String cancelResponse = cancelResult.getResponse().getContentAsString();
        Long cancellationId = objectMapper.readTree(cancelResponse).get("cancellationId").asLong();
        String cancellationStatus = objectMapper.readTree(cancelResponse).get("cancellationStatus").asText();

        // Then: 취소가 요청되어야 함
        assertThat(cancellationId).isNotNull();
        assertThat(cancellationStatus).isEqualTo("APPROVED");

        // When: 취소 상태 조회
        mockMvc.perform(get("/api/orders/{orderId}/cancellation-status", orderId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancellationId").value(cancellationId))
                .andExpect(jsonPath("$.orderId").value(orderId))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reason").value("상품이 마음에 들지 않습니다."));
    }
}
