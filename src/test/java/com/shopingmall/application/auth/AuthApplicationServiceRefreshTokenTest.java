package com.shopingmall.application.auth;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.model.MemberRole;
import com.shopingmall.domain.auth.model.RefreshToken;
import com.shopingmall.domain.auth.repository.RefreshTokenRepository;
import com.shopingmall.domain.auth.service.MemberDomainService;
import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import com.shopingmall.infrastructure.security.jwt.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@DisplayName("AuthApplicationService 리프레시 토큰 테스트")
@ExtendWith(MockitoExtension.class)
public class AuthApplicationServiceRefreshTokenTest {

    @Mock
    private MemberDomainService memberDomainService;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    private AuthApplicationService authApplicationService;

    @BeforeEach
    public void setUp() {
        authApplicationService = new AuthApplicationService(
                memberDomainService,
                refreshTokenRepository,
                jwtTokenProvider
        );
    }

    // ============ login + refreshToken 저장 테스트 ============

    @Test
    @DisplayName("로그인 성공 - 액세스 토큰과 리프레시 토큰이 함께 발급되고 리프레시 토큰이 저장된다")
    public void testLoginSuccessWithRefreshToken() {
        // Given: 저장된 회원
        String username = "testuser";
        String password = "Password123!";

        Member member = Member.createUser(username, "encrypted", "테스트", "test@test.com", "010-1234-5678");
        member = setMemberId(member, 1L);

        String accessToken = "access.token.here";
        String refreshToken = "refresh.token.here";
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);

        when(memberDomainService.login(username, password)).thenReturn(member);
        when(jwtTokenProvider.createAccessToken(member.getId(), member.getUsername(), member.getRole().name()))
                .thenReturn(accessToken);
        when(jwtTokenProvider.createRefreshToken(member.getId())).thenReturn(refreshToken);
        when(jwtTokenProvider.getRefreshTokenExpirationTime()).thenReturn(expiresAt);
        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // When: 로그인 요청
        AuthApplicationService.LoginResult result = authApplicationService.login(username, password);

        // Then: 액세스 토큰, 리프레시 토큰, 회원 정보가 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result.accessToken()).isEqualTo(accessToken);
        assertThat(result.refreshToken()).isEqualTo(refreshToken);
        assertThat(result.memberId()).isEqualTo(1L);
        verify(refreshTokenRepository, times(1)).save(any(RefreshToken.class));
    }

    // ============ refreshAccessToken 테스트 ============

    @Test
    @DisplayName("액세스 토큰 재발급 성공 - 유효한 리프레시 토큰으로 새 액세스 토큰이 발급된다")
    public void testRefreshAccessTokenSuccess() {
        // Given: 저장된 리프레시 토큰
        Long memberId = 1L;
        String refreshToken = "valid.refresh.token";
        String newAccessToken = "new.access.token";

        RefreshToken storedToken = RefreshToken.create(
                memberId,
                refreshToken,
                LocalDateTime.now().plusDays(7)
        );

        Member member = Member.createUser("testuser", "encrypted", "테스트", "test@test.com", "010-1234-5678");
        member = setMemberId(member, memberId);

        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(String.valueOf(memberId));

        when(jwtTokenProvider.isValidToken(refreshToken)).thenReturn(true);
        when(refreshTokenRepository.findByToken(refreshToken)).thenReturn(Optional.of(storedToken));
        when(jwtTokenProvider.parseClaims(refreshToken)).thenReturn(claims);
        when(memberDomainService.getById(memberId)).thenReturn(member);
        when(jwtTokenProvider.createAccessToken(memberId, member.getUsername(), member.getRole().name()))
                .thenReturn(newAccessToken);

        // When: 토큰 재발급 요청
        AuthApplicationService.TokenRefreshResult result = authApplicationService.refreshAccessToken(refreshToken);

        // Then: 새 액세스 토큰이 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result.accessToken()).isEqualTo(newAccessToken);
        assertThat(result.refreshToken()).isEqualTo(refreshToken);
    }

    @Test
    @DisplayName("액세스 토큰 재발급 실패 - null 리프레시 토큰이면 예외 발생(400)")
    public void testRefreshAccessTokenFailedNullToken() {
        // When & Then: null 토큰으로 요청
        assertThatThrownBy(() -> authApplicationService.refreshAccessToken(null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("리프레시 토큰이 필요");
    }

    @Test
    @DisplayName("액세스 토큰 재발급 실패 - 유효하지 않은 리프레시 토큰이면 예외 발생(400)")
    public void testRefreshAccessTokenFailedInvalidToken() {
        // Given: 유효하지 않은 토큰
        String invalidToken = "invalid.token";
        when(jwtTokenProvider.isValidToken(invalidToken)).thenReturn(false);

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> authApplicationService.refreshAccessToken(invalidToken))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("리프레시 토큰이 유효하지 않습니다");
    }

    @Test
    @DisplayName("액세스 토큰 재발급 실패 - 저장된 리프레시 토큰이 없으면 예외 발생(400)")
    public void testRefreshAccessTokenFailedNotStored() {
        // Given: 저장되지 않은 토큰
        String validToken = "valid.but.not.stored";
        when(jwtTokenProvider.isValidToken(validToken)).thenReturn(true);
        when(refreshTokenRepository.findByToken(validToken)).thenReturn(Optional.empty());

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> authApplicationService.refreshAccessToken(validToken))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("리프레시 토큰을 찾을 수 없습니다");
    }

    @Test
    @DisplayName("액세스 토큰 재발급 실패 - 리프레시 토큰이 만료되었으면 예외 발생(400)")
    public void testRefreshAccessTokenFailedExpiredToken() {
        // Given: 만료된 토큰
        String expiredToken = "expired.refresh.token";
        RefreshToken storedToken = RefreshToken.create(
                1L,
                expiredToken,
                LocalDateTime.now().minusDays(1)  // 어제 만료됨
        );

        when(jwtTokenProvider.isValidToken(expiredToken)).thenReturn(true);
        when(refreshTokenRepository.findByToken(expiredToken)).thenReturn(Optional.of(storedToken));
        doNothing().when(refreshTokenRepository).delete(storedToken);

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> authApplicationService.refreshAccessToken(expiredToken))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("리프레시 토큰이 만료되었습니다");

        // 만료된 토큰은 삭제되어야 함
        verify(refreshTokenRepository, times(1)).delete(storedToken);
    }

    // ============ logout 테스트 ============

    @Test
    @DisplayName("로그아웃 성공 - 회원의 리프레시 토큰이 삭제된다")
    public void testLogoutSuccess() {
        // Given: 로그아웃할 회원 ID
        Long memberId = 1L;
        doNothing().when(refreshTokenRepository).deleteByMemberId(memberId);

        // When: 로그아웃 요청
        authApplicationService.logout(memberId);

        // Then: 리프레시 토큰이 삭제되어야 함
        verify(refreshTokenRepository, times(1)).deleteByMemberId(memberId);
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
