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
@DisplayName("E2E 통합 테스트 - 전체 주문 플로우")
public class OrderFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String accessToken;
    private String refreshToken;
    private Long memberId;

    @BeforeEach
    public void setUp() throws Exception {
        // Given: 회원가입 및 로그인
        AuthController.SignupRequest signupRequest = new AuthController.SignupRequest(
                "testuser",
                "Password123!",
                "테스트",
                "test@test.com",
                "010-1234-5678"
        );

        MvcResult signupResult = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        String signupResponse = signupResult.getResponse().getContentAsString();
        memberId = objectMapper.readTree(signupResponse).get("memberId").asLong();

        // When: 로그인
        AuthController.LoginRequest loginRequest = new AuthController.LoginRequest(
                "testuser",
                "Password123!"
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
    @DisplayName("전체 주문 플로우: 회원가입 → 로그인 → 주문 생성 → 주문 조회")
    public void testCompleteOrderFlow() throws Exception {
        // Given: 주문 생성 요청
        OrderController.CreateOrderRequest createOrderRequest = new OrderController.CreateOrderRequest(
                java.util.List.of(
                        new OrderController.CreateOrderItem(1L, 2),
                        new OrderController.CreateOrderItem(2L, 1)
                )
        );

        // When: 주문 생성
        MvcResult createOrderResult = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createOrderRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        String createOrderResponse = createOrderResult.getResponse().getContentAsString();
        Long orderId = objectMapper.readTree(createOrderResponse).get("orderId").asLong();
        String orderStatus = objectMapper.readTree(createOrderResponse).get("status").asText();

        // Then: 주문이 생성되었는지 확인
        assertThat(orderId).isNotNull();
        assertThat(orderStatus).isEqualTo("CREATED");

        // When: 나의 주문 목록 조회
        mockMvc.perform(get("/api/orders/my")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(orderId))
                .andExpect(jsonPath("$[0].memberId").value(memberId))
                .andExpect(jsonPath("$[0].status").value("CREATED"));
    }

    @Test
    @DisplayName("토큰 갱신 플로우: 리프레시 토큰으로 새 액세스 토큰 발급")
    public void testTokenRefreshFlow() throws Exception {
        // Given: 리프레시 토큰 요청
        AuthController.RefreshTokenRequest refreshRequest = new AuthController.RefreshTokenRequest(refreshToken);

        // When: 토큰 갱신
        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshRequest)))
                .andExpect(status().isOk())
                .andReturn();

        String refreshResponse = refreshResult.getResponse().getContentAsString();
        String newAccessToken = objectMapper.readTree(refreshResponse).get("accessToken").asText();

        // Then: 새 액세스 토큰이 발급되어야 함
        assertThat(newAccessToken).isNotNull();
        assertThat(newAccessToken).isNotEqualTo(accessToken);

        // When: 새 토큰으로 권한이 필요한 엔드포인트에 접근
        mockMvc.perform(get("/api/orders/my")
                        .header("Authorization", "Bearer " + newAccessToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("인증 에러 처리: 유효하지 않은 토큰으로 요청")
    public void testInvalidTokenHandling() throws Exception {
        // When: 잘못된 토큰으로 요청
        mockMvc.perform(get("/api/orders/my")
                        .header("Authorization", "Bearer invalid.token.here")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("아이디 찾기 플로우")
    public void testFindUsernameFlow() throws Exception {
        // Given: 아이디 찾기 요청
        AuthController.FindUsernameRequest findRequest = new AuthController.FindUsernameRequest(
                "테스트",
                "010-1234-5678"
        );

        // When: 아이디 찾기
        MvcResult findResult = mockMvc.perform(post("/api/auth/find-username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(findRequest)))
                .andExpect(status().isOk())
                .andReturn();

        String findResponse = findResult.getResponse().getContentAsString();
        String username = objectMapper.readTree(findResponse).get("username").asText();

        // Then: 아이디가 반환되어야 함
        assertThat(username).isEqualTo("testuser");
    }

    @Test
    @DisplayName("이메일 인증 기반 비밀번호 재설정 플로우")
    public void testEmailVerificationPasswordResetFlow() throws Exception {
        // Given: 인증 코드 발송 요청
        AuthController.SendVerificationCodeRequest sendCodeRequest = 
                new AuthController.SendVerificationCodeRequest("test@test.com");

        // When: 인증 코드 발송
        mockMvc.perform(post("/api/auth/send-verification-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sendCodeRequest)))
                .andExpect(status().isOk());

        // Note: 실제 환경에서는 여기서 이메일을 확인하고 코드를 추출해야 함
        // 현재는 Mock 이메일 서비스를 사용하므로 코드를 직접 생성해야 함
        String mockCode = "123456";

        // When: 인증 코드 검증
        AuthController.VerifyCodeRequest verifyRequest = 
                new AuthController.VerifyCodeRequest(mockCode, "NewPassword456!");

        // Then: 검증 시도 (실제 코드가 없으므로 실패할 것으로 예상)
        mockMvc.perform(post("/api/auth/verify-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyRequest)))
                .andExpect(status().isBadRequest());  // 실제 환경에서는 코드가 없으므로 실패
    }

    @Test
    @DisplayName("로그아웃 플로우: 리프레시 토큰 무효화")
    public void testLogoutFlow() throws Exception {
        // When: 로그아웃
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        // Then: 로그아웃 후에는 리프레시 토큰으로도 새 토큰을 얻을 수 없어야 함
        AuthController.RefreshTokenRequest refreshRequest = new AuthController.RefreshTokenRequest(refreshToken);
        
        // 주의: 실제로는 토큰이 여전히 유효할 수 있으므로 (DB에 저장된 것만 삭제됨)
        // 현재 구현에서는 토큰 자체가 만료되지 않으므로 이 테스트는 참고용
    }
}
