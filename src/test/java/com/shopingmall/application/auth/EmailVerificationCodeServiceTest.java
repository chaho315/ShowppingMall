package com.shopingmall.application.auth;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.shopingmall.domain.auth.model.EmailVerificationCode;
import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.repository.EmailVerificationCodeRepository;
import com.shopingmall.domain.auth.repository.RefreshTokenRepository;
import com.shopingmall.domain.auth.service.MemberDomainService;
import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import com.shopingmall.infrastructure.security.jwt.JwtTokenProvider;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@DisplayName("이메일 인증 기반 비밀번호 재설정 테스트")
@ExtendWith(MockitoExtension.class)
public class EmailVerificationCodeServiceTest {

    @Mock
    private MemberDomainService memberDomainService;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private EmailVerificationCodeRepository emailVerificationCodeRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    private AuthApplicationService authApplicationService;

    @BeforeEach
    public void setUp() {
        authApplicationService = new AuthApplicationService(
                memberDomainService,
                refreshTokenRepository,
                emailVerificationCodeRepository,
                emailService,
                jwtTokenProvider
        );
    }

    // ============ sendVerificationCode 테스트 ============

    @Test
    @DisplayName("인증 코드 발송 성공 - 이메일로 6자리 코드가 발송된다")
    public void testSendVerificationCodeSuccess() {
        // Given: 등록된 이메일
        String email = "user@test.com";
        Member member = Member.createUser("testuser", "encrypted", "테스트", email, "010-1234-5678");
        member = setMemberId(member, 1L);

        when(memberDomainService.findByEmail(email)).thenReturn(Optional.of(member));
        when(emailVerificationCodeRepository.save(any(EmailVerificationCode.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(emailVerificationCodeRepository).deleteByMemberId(member.getId());
        doNothing().when(emailService).sendVerificationCode(eq(email), anyString());

        // When: 인증 코드 발송 요청
        authApplicationService.sendVerificationCode(email);

        // Then: 이메일 서비스가 호출되어야 함
        ArgumentCaptor<String> emailCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(1)).sendVerificationCode(emailCaptor.capture(), codeCaptor.capture());

        assertThat(emailCaptor.getValue()).isEqualTo(email);
        assertThat(codeCaptor.getValue()).matches("\\d{6}"); // 6자리 숫자
    }

    @Test
    @DisplayName("인증 코드 발송 실패 - 등록되지 않은 이메일이면 404 예외 발생")
    public void testSendVerificationCodeFailedNotFound() {
        // Given: 등록되지 않은 이메일
        String email = "notfound@test.com";
        when(memberDomainService.findByEmail(email)).thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> authApplicationService.sendVerificationCode(email))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("등록되지 않은 이메일");
    }

    // ============ verifyCode 테스트 ============

    @Test
    @DisplayName("인증 코드 검증 성공 - 코드가 검증되고 비밀번호가 재설정된다")
    public void testVerifyCodeSuccess() {
        // Given: 유효한 인증 코드
        String code = "123456";
        String newPassword = "NewPassword123!";
        Member member = Member.createUser("testuser", "oldencrypted", "테스트", "user@test.com", "010-1234-5678");
        member = setMemberId(member, 1L);

        EmailVerificationCode verificationCode = EmailVerificationCode.create(
                member.getId(),
                code,
                LocalDateTime.now().plusMinutes(5)
        );

        when(emailVerificationCodeRepository.findByCode(code)).thenReturn(Optional.of(verificationCode));
        when(emailVerificationCodeRepository.save(any(EmailVerificationCode.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(memberDomainService.getById(member.getId())).thenReturn(member);
        doNothing().when(memberDomainService)
                .resetPassword(member.getUsername(), member.getEmail(), newPassword);

        // When: 코드 검증 요청
        String result = authApplicationService.verifyCode(code, newPassword);

        // Then: 검증 성공 및 비밀번호 재설정됨
        assertThat(result).isEqualTo("password-reset-confirmed");
        assertThat(verificationCode.isVerified()).isTrue();
        verify(memberDomainService, times(1))
                .resetPassword(member.getUsername(), member.getEmail(), newPassword);
    }

    @Test
    @DisplayName("인증 코드 검증 실패 - 유효하지 않은 코드이면 400 예외 발생")
    public void testVerifyCodeFailedInvalidCode() {
        // Given: 존재하지 않는 코드
        String invalidCode = "000000";
        when(emailVerificationCodeRepository.findByCode(invalidCode)).thenReturn(Optional.empty());

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> authApplicationService.verifyCode(invalidCode, "NewPassword123!"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("유효하지 않은 인증 코드");
    }

    @Test
    @DisplayName("인증 코드 검증 실패 - 만료된 코드이면 400 예외 발생")
    public void testVerifyCodeFailedExpiredCode() {
        // Given: 만료된 인증 코드
        String code = "123456";
        EmailVerificationCode expiredCode = EmailVerificationCode.create(
                1L,
                code,
                LocalDateTime.now().minusMinutes(1)  // 1분 전 만료
        );

        when(emailVerificationCodeRepository.findByCode(code)).thenReturn(Optional.of(expiredCode));
        doNothing().when(emailVerificationCodeRepository).delete(expiredCode);

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> authApplicationService.verifyCode(code, "NewPassword123!"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("만료");

        verify(emailVerificationCodeRepository, times(1)).delete(expiredCode);
    }

    @Test
    @DisplayName("인증 코드 검증 실패 - 이미 사용한 코드이면 400 예외 발생")
    public void testVerifyCodeFailedAlreadyVerified() {
        // Given: 이미 검증된 코드
        String code = "123456";
        EmailVerificationCode alreadyVerified = EmailVerificationCode.create(
                1L,
                code,
                LocalDateTime.now().plusMinutes(5)
        );
        alreadyVerified.verify();  // 이미 검증 표시

        when(emailVerificationCodeRepository.findByCode(code)).thenReturn(Optional.of(alreadyVerified));

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> authApplicationService.verifyCode(code, "NewPassword123!"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("이미 사용한");
    }

    // 헬퍼 메서드
    private Member setMemberId(Member member, Long id) {
        try {
            var field = Member.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(member, id);
            return member;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
