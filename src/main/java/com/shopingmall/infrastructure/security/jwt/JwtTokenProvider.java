package com.shopingmall.infrastructure.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenProvider {

    private final SecretKey secretKey;
    private final long accessTokenExpirationSeconds;
    private final long refreshTokenExpirationSeconds;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-expiration-seconds}") long accessTokenExpirationSeconds,
            @Value("${jwt.refresh-token-expiration-seconds}") long refreshTokenExpirationSeconds
    ) {
        this.secretKey = createSigningKey(secret);
        this.accessTokenExpirationSeconds = accessTokenExpirationSeconds;
        this.refreshTokenExpirationSeconds = refreshTokenExpirationSeconds;
    }

    public String createAccessToken(Long memberId, String username, String role) {
        // 인증된 사용자 식별자와 권한 정보를 claim으로 포함해 서버가 무상태로 인가 판단을 수행하게 한다.
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(accessTokenExpirationSeconds);

        return Jwts.builder()
                .subject(username)
                .claim("memberId", memberId)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey)
                .compact();
    }

    public String createRefreshToken(Long memberId) {
        // 리프레시 토큰은 액세스 토큰보다 훨씬 긴 만료 시간을 가지며 토큰 재발급에만 사용된다.
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(refreshTokenExpirationSeconds);

        return Jwts.builder()
                .subject(String.valueOf(memberId))
                .claim("type", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey)
                .compact();
    }

    public LocalDateTime getRefreshTokenExpirationTime() {
        // 리프레시 토큰 저장 시 데이터베이스에 만료 시각을 함께 기록하기 위해 시간을 계산해 반환한다.
        return LocalDateTime.now(ZoneId.systemDefault()).plusSeconds(refreshTokenExpirationSeconds);
    }

    public Claims parseClaims(String token) {
        // 요청 헤더에서 전달된 JWT를 파싱해 서명 검증과 만료 검증을 동시에 수행한다.
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isValidToken(String token) {
        // 토큰 유효성 판단이 필요할 때 파싱 성공 여부를 재사용할 수 있도록 검증 메서드를 분리한다.
        try {
            parseClaims(token);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private SecretKey createSigningKey(String secret) {
        // 운영 환경에서는 충분히 긴 Base64 인코딩 시크릿을 권장하고, 개발 편의상 일반 문자열도 허용한다.
        try {
            return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        } catch (Exception ex) {
            return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        }
    }
}
