package com.shopingmall.interfaces.auth;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopingmall.application.auth.AuthApplicationService;
import com.shopingmall.infrastructure.security.jwt.JwtPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@DisplayName("AuthController 리프레시 토큰 엔드포인트 테스트")
@ExtendWith(MockitoExtension.class)
public class AuthControllerRefreshTokenTest {

    private MockMvc mockMvc;

    @Mock
    private AuthApplicationService authApplicationService;

    private ObjectMapper objectMapper;

    @BeforeEach
    public void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authApplicationService))
                .build();
    }

    // ============ /api/auth/refresh 엔드포인트 테스트 ============

    @Test
    @DisplayName("액세스 토큰 재발급 성공 - 200 OK 응답")
    public void testRefreshTokenSuccess() throws Exception {
        // Given: 리프레시 토큰 요청
        String refreshToken = "stored.refresh.token.value";
        String newAccessToken = "new.access.token.value";

        AuthController.RefreshTokenRequest request = new AuthController.RefreshTokenRequest(refreshToken);
        AuthApplicationService.TokenRefreshResult result =
                new AuthApplicationService.TokenRefreshResult(newAccessToken, refreshToken);

        when(authApplicationService.refreshAccessToken(refreshToken)).thenReturn(result);

        // When & Then: 요청이 성공하고 새 토큰을 받음
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value(newAccessToken))
                .andExpect(jsonPath("$.refreshToken").value(refreshToken));

        verify(authApplicationService, times(1)).refreshAccessToken(refreshToken);
    }

    @Test
    @DisplayName("액세스 토큰 재발급 실패 - 유효하지 않은 토큰 시 400 Bad Request")
    public void testRefreshTokenFailedInvalidToken() throws Exception {
        // Given: 유효하지 않은 토큰
        String invalidToken = "invalid.token";
        AuthController.RefreshTokenRequest request = new AuthController.RefreshTokenRequest(invalidToken);

        when(authApplicationService.refreshAccessToken(invalidToken))
                .thenThrow(new com.shopingmall.domain.common.exception.BadRequestException("리프레시 토큰이 유효하지 않습니다"));

        // When & Then: 400 에러 응답
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    // ============ /api/auth/logout 엔드포인트 테스트 ============

    @Test
    @DisplayName("로그아웃 성공 - 204 No Content 응답")
    public void testLogoutSuccess() throws Exception {
        // Given: 로그인된 사용자
        Long memberId = 1L;

        doNothing().when(authApplicationService).logout(memberId);

        // When & Then: 요청이 성공하고 204 응답
        mockMvc.perform(post("/api/auth/logout")
                        .principal(getJwtPrincipal(memberId))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(authApplicationService, times(1)).logout(memberId);
    }

    // ============ /api/auth/login 엔드포인트 테스트 (업데이트됨) ============

    @Test
    @DisplayName("로그인 성공 - 액세스 토큰과 리프레시 토큰이 함께 반환된다")
    public void testLoginSuccessWithRefreshToken() throws Exception {
        // Given: 로그인 요청
        String username = "testuser";
        String password = "Password123!";

        AuthController.LoginRequest request = new AuthController.LoginRequest(username, password);
        AuthApplicationService.LoginResult loginResult =
                new AuthApplicationService.LoginResult(
                        "access.token",
                        "refresh.token",
                        1L,
                        username,
                        "USER"
                );

        when(authApplicationService.login(username, password)).thenReturn(loginResult);

        // When & Then: 로그인 응답에 리프레시 토큰이 포함됨
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("access.token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh.token"))
                .andExpect(jsonPath("$.memberId").value(1))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.role").value("USER"));

        verify(authApplicationService, times(1)).login(username, password);
    }

    // 헬퍼 메서드
    private org.springframework.security.core.Authentication getJwtPrincipal(Long memberId) {
        JwtPrincipal principal = new JwtPrincipal(memberId, "testuser", "USER");
        return new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities()
        );
    }
}
