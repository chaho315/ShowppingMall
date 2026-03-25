package com.shopingmall.domain.auth.model;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("EmailVerificationCode 엔티티 테스트")
public class EmailVerificationCodeTest {

    @Test
    @DisplayName("이메일 인증 코드 생성 성공")
    public void testCreateEmailVerificationCode() {
        // Given: 코드 생성 데이터
        Long memberId = 1L;
        String code = "123456";
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(5);

        // When: 인증 코드 생성
        EmailVerificationCode verificationCode = EmailVerificationCode.create(memberId, code, expiresAt);

        // Then: 코드 정보가 올바르게 저장되어야 함
        assertThat(verificationCode.getMemberId()).isEqualTo(memberId);
        assertThat(verificationCode.getCode()).isEqualTo(code);
        assertThat(verificationCode.getExpiresAt()).isEqualTo(expiresAt);
        assertThat(verificationCode.getCreatedAt()).isNotNull();
        assertThat(verificationCode.getVerifiedAt()).isNull();
        assertThat(verificationCode.isVerified()).isFalse();
    }

    @Test
    @DisplayName("인증 코드가 만료되지 않았을 때 isExpired() 반환값은 false")
    public void testIsNotExpired() {
        // Given: 미래에 만료될 코드
        LocalDateTime futureTime = LocalDateTime.now().plusMinutes(5);
        EmailVerificationCode verificationCode = EmailVerificationCode.create(1L, "123456", futureTime);

        // When & Then: 만료되지 않음
        assertThat(verificationCode.isExpired()).isFalse();
    }

    @Test
    @DisplayName("인증 코드가 만료되었을 때 isExpired() 반환값은 true")
    public void testIsExpired() {
        // Given: 과거에 만료된 코드
        LocalDateTime pastTime = LocalDateTime.now().minusMinutes(1);
        EmailVerificationCode verificationCode = EmailVerificationCode.create(1L, "123456", pastTime);

        // When & Then: 만료됨
        assertThat(verificationCode.isExpired()).isTrue();
    }

    @Test
    @DisplayName("인증 코드 검증 처리 - verify() 호출 후 검증됨 상태로 변경된다")
    public void testVerifyCode() {
        // Given: 인증 코드
        EmailVerificationCode verificationCode = EmailVerificationCode.create(
                1L,
                "123456",
                LocalDateTime.now().plusMinutes(5)
        );

        // When: 검증 처리
        verificationCode.verify();

        // Then: 검증된 상태로 변경됨
        assertThat(verificationCode.isVerified()).isTrue();
        assertThat(verificationCode.getVerifiedAt()).isNotNull();
    }

    @Test
    @DisplayName("인증 코드 생성 시 createdAt이 자동으로 설정된다")
    public void testCreatedAtAutoSet() {
        // Given: 코드 생성
        LocalDateTime beforeCreate = LocalDateTime.now();
        EmailVerificationCode verificationCode = EmailVerificationCode.create(
                1L,
                "123456",
                LocalDateTime.now().plusMinutes(5)
        );
        LocalDateTime afterCreate = LocalDateTime.now();

        // Then: createdAt이 설정되어야 함
        assertThat(verificationCode.getCreatedAt()).isNotNull();
        assertThat(verificationCode.getCreatedAt()).isAfterOrEqualTo(beforeCreate);
        assertThat(verificationCode.getCreatedAt()).isBeforeOrEqualTo(afterCreate.plusSeconds(1));
    }

    @Test
    @DisplayName("인증 코드에서 memberId와 code가 정확히 저장된다")
    public void testMemberIdAndCodeStorage() {
        // Given: 특정 회원의 인증 코드
        Long memberId = 999L;
        String codeValue = "654321";

        // When: 코드 생성
        EmailVerificationCode verificationCode = EmailVerificationCode.create(
                memberId,
                codeValue,
                LocalDateTime.now().plusMinutes(5)
        );

        // Then: 정확하게 저장되어야 함
        assertThat(verificationCode.getMemberId()).isEqualTo(999L);
        assertThat(verificationCode.getCode()).isEqualTo(codeValue);
    }
}
