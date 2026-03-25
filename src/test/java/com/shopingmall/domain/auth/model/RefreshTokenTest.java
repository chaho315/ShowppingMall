package com.shopingmall.domain.auth.model;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("RefreshToken 엔티티 테스트")
public class RefreshTokenTest {

    @Test
    @DisplayName("리프레시 토큰 생성 성공")
    public void testCreateRefreshToken() {
        // Given: 토큰 생성 데이터
        Long memberId = 1L;
        String token = "refresh.token.value";
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);

        // When: 리프레시 토큰 생성
        RefreshToken refreshToken = RefreshToken.create(memberId, token, expiresAt);

        // Then: 토큰 정보가 올바르게 저장되어야 함
        assertThat(refreshToken.getMemberId()).isEqualTo(memberId);
        assertThat(refreshToken.getToken()).isEqualTo(token);
        assertThat(refreshToken.getExpiresAt()).isEqualTo(expiresAt);
        assertThat(refreshToken.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("리프레시 토큰이 만료되지 않았을 때 isExpired() 반환값은 false")
    public void testIsNotExpired() {
        // Given: 미래에 만료될 토큰
        LocalDateTime futureTime = LocalDateTime.now().plusDays(7);
        RefreshToken refreshToken = RefreshToken.create(1L, "token", futureTime);

        // When & Then: 만료되지 않음
        assertThat(refreshToken.isExpired()).isFalse();
    }

    @Test
    @DisplayName("리프레시 토큰이 만료되었을 때 isExpired() 반환값은 true")
    public void testIsExpired() {
        // Given: 과거에 만료된 토큰
        LocalDateTime pastTime = LocalDateTime.now().minusDays(1);
        RefreshToken refreshToken = RefreshToken.create(1L, "token", pastTime);

        // When & Then: 만료됨
        assertThat(refreshToken.isExpired()).isTrue();
    }

    @Test
    @DisplayName("리프레시 토큰이 현재 시간과 같을 때 isExpired() 반환값은 true")
    public void testIsExpiredAtCurrentTime() {
        // Given: 정확히 현재 시간에 만료되는 토큰 (약간의 시간차 고려)
        LocalDateTime now = LocalDateTime.now();
        RefreshToken refreshToken = RefreshToken.create(1L, "token", now);

        // When & Then: 만료됨 (isAfter는 초과인지 확인하므로)
        // 거의 동시에 실행되므로 true일 가능성이 높음
        assertThat(refreshToken.isExpired()).isTrue();
    }

    @Test
    @DisplayName("리프레시 토큰 생성 시 createdAt이 자동으로 설정된다")
    public void testCreatedAtAutoSet() {
        // Given: 토큰 생성
        LocalDateTime beforeCreate = LocalDateTime.now();
        RefreshToken refreshToken = RefreshToken.create(1L, "token", LocalDateTime.now().plusDays(7));
        LocalDateTime afterCreate = LocalDateTime.now();

        // Then: createdAt이 설정되어야 함
        assertThat(refreshToken.getCreatedAt()).isNotNull();
        assertThat(refreshToken.getCreatedAt()).isAfterOrEqualTo(beforeCreate);
        assertThat(refreshToken.getCreatedAt()).isBeforeOrEqualTo(afterCreate.plusSeconds(1));
    }

    @Test
    @DisplayName("리프레시 토큰에서 memberId와 token이 정확히 저장된다")
    public void testMemberIdAndTokenStorage() {
        // Given: 특정 회원의 토큰
        Long memberId = 999L;
        String tokenValue = "very.long.token.value.with.many.characters.refresh.token.jwt.value";

        // When: 토큰 생성
        RefreshToken refreshToken = RefreshToken.create(memberId, tokenValue, LocalDateTime.now().plusDays(7));

        // Then: 정확하게 저장되어야 함
        assertThat(refreshToken.getMemberId()).isEqualTo(999L);
        assertThat(refreshToken.getToken()).isEqualTo(tokenValue);
    }
}
