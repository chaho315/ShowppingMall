package com.shopingmall.interfaces.auth;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopingmall.application.auth.AuthApplicationService;
import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import com.shopingmall.interfaces.web.auth.AuthController;

@DisplayName("이메일 인증 엔드포인트 테스트")
@ExtendWith(MockitoExtension.class)
public class EmailVerificationControllerTest {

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

    // ============ /api/auth/send-verification-code 엔드포인트 테스트 ============

    @Test
    @DisplayName("인증 코드 발송 성공 - 200 OK 응답")
    public void testSendVerificationCodeSuccess() throws Exception {
        // Given: 인증 코드 발송 요청
        String email = "user@test.com";
        AuthController.SendVerificationCodeRequest request = new AuthController.SendVerificationCodeRequest(email);

        doNothing().when(authApplicationService).sendVerificationCode(email);

        // When & Then: 요청이 성공함
        mockMvc.perform(post("/api/auth/send-verification-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(authApplicationService, times(1)).sendVerificationCode(email);
    }

    @Test
    @DisplayName("인증 코드 발송 실패 - 등록되지 않은 이메일 시 404 Not Found")
    public void testSendVerificationCodeFailedNotFound() throws Exception {
        // Given: 등록되지 않은 이메일
        String email = "notfound@test.com";
        AuthController.SendVerificationCodeRequest request = new AuthController.SendVerificationCodeRequest(email);

        when(authApplicationService.sendVerificationCode(email))
                .thenThrow(new NotFoundException("등록되지 않은 이메일입니다."));

        // When & Then: 404 에러 응답
        mockMvc.perform(post("/api/auth/send-verification-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    // ============ /api/auth/verify-code 엔드포인트 테스트 ============

    @Test
    @DisplayName("인증 코드 검증 성공 - 200 OK 응답")
    public void testVerifyCodeSuccess() throws Exception {
        // Given: 코드 검증 요청
        String code = "123456";
        String newPassword = "NewPassword123!";
        AuthController.VerifyCodeRequest request = new AuthController.VerifyCodeRequest(code, newPassword);

        when(authApplicationService.verifyCode(code, newPassword))
                .thenReturn("password-reset-confirmed");

        // When & Then: 요청이 성공하고 상태 응답
        mockMvc.perform(post("/api/auth/verify-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("password-reset-confirmed"));

        verify(authApplicationService, times(1)).verifyCode(code, newPassword);
    }

    @Test
    @DisplayName("인증 코드 검증 실패 - 유효하지 않은 코드 시 400 Bad Request")
    public void testVerifyCodeFailedInvalidCode() throws Exception {
        // Given: 유효하지 않은 코드
        String invalidCode = "000000";
        String newPassword = "NewPassword123!";
        AuthController.VerifyCodeRequest request = new AuthController.VerifyCodeRequest(invalidCode, newPassword);

        when(authApplicationService.verifyCode(invalidCode, newPassword))
                .thenThrow(new BadRequestException("유효하지 않은 인증 코드입니다."));

        // When & Then: 400 에러 응답
        mockMvc.perform(post("/api/auth/verify-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("인증 코드 검증 실패 - 만료된 코드 시 400 Bad Request")
    public void testVerifyCodeFailedExpiredCode() throws Exception {
        // Given: 만료된 코드
        String expiredCode = "123456";
        String newPassword = "NewPassword123!";
        AuthController.VerifyCodeRequest request = new AuthController.VerifyCodeRequest(expiredCode, newPassword);

        when(authApplicationService.verifyCode(expiredCode, newPassword))
                .thenThrow(new BadRequestException("인증 코드가 만료되었습니다."));

        // When & Then: 400 에러 응답
        mockMvc.perform(post("/api/auth/verify-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
