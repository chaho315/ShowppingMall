package com.shopingmall.application.auth;

import com.shopingmall.domain.auth.model.EmailVerificationCode;
import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.model.RefreshToken;
import com.shopingmall.domain.auth.repository.EmailVerificationCodeRepository;
import com.shopingmall.domain.auth.repository.RefreshTokenRepository;
import com.shopingmall.domain.auth.service.MemberDomainService;
import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import com.shopingmall.infrastructure.security.jwt.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class AuthApplicationService {

    private final MemberDomainService memberDomainService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailVerificationCodeRepository emailVerificationCodeRepository;
    private final EmailService emailService;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${email.verification-code-expiration-seconds:300}")
    private long verificationCodeExpirationSeconds;

    @Transactional
    public Member signUp(String username, String password, String name, String email, String phoneNumber) {
        // 회원가입 유스케이스는 도메인 검증과 저장을 담당하는 도메인 서비스를 직접 위임 호출한다.
        return memberDomainService.signUp(username, password, name, email, phoneNumber);
    }

    @Transactional
    public LoginResult login(String username, String password) {
        // 로그인 성공 시 회원 식별 정보와 권한을 포함하는 JWT를 즉시 발급해 무상태 인증을 구성한다.
        Member member = memberDomainService.login(username, password);
        String accessToken = jwtTokenProvider.createAccessToken(member.getId(), member.getUsername(), member.getRole().name());
        String refreshToken = jwtTokenProvider.createRefreshToken(member.getId());
        
        // 리프레시 토큰을 데이터베이스에 저장해 향후 토큰 재발급 시 검증할 수 있게 한다.
        RefreshToken refreshTokenEntity = RefreshToken.create(
                member.getId(),
                refreshToken,
                jwtTokenProvider.getRefreshTokenExpirationTime()
        );
        refreshTokenRepository.save(refreshTokenEntity);
        
        return new LoginResult(accessToken, refreshToken, member.getId(), member.getUsername(), member.getRole().name());
    }

    @Transactional
    public TokenRefreshResult refreshAccessToken(String refreshToken) {
        // 리프레시 토큰 유효성을 검증한 후 새 액세스 토큰을 발급한다.
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BadRequestException("리프레시 토큰이 필요합니다.");
        }

        // 리프레시 토큰이 유효한지 검증한다(서명, 만료 시각).
        if (!jwtTokenProvider.isValidToken(refreshToken)) {
            throw new BadRequestException("리프레시 토큰이 유효하지 않습니다.");
        }

        // 데이터베이스에 저장된 리프레시 토큰과 일치하는지 재확인해 토큰 탈취 방지를 강화한다.
        RefreshToken storedToken = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new BadRequestException("리프레시 토큰을 찾을 수 없습니다."));

        // 저장된 토큰이 만료되었는지 확인한다.
        if (storedToken.isExpired()) {
            refreshTokenRepository.delete(storedToken);
            throw new BadRequestException("리프레시 토큰이 만료되었습니다.");
        }

        // 토큰에서 회원 ID를 추출해 회원 정보를 조회한다.
        Claims claims = jwtTokenProvider.parseClaims(refreshToken);
        Long memberId = Long.parseLong(String.valueOf(claims.getSubject()));

        Member member = memberDomainService.getById(memberId);

        // 새 액세스 토큰만 발급하면 되므로 기존 리프레시 토큰은 재사용한다.
        String newAccessToken = jwtTokenProvider.createAccessToken(
                member.getId(),
                member.getUsername(),
                member.getRole().name()
        );

        return new TokenRefreshResult(newAccessToken, refreshToken);
    }

    @Transactional
    public void logout(Long memberId) {
        // 로그아웃 시 데이터베이스에 저장된 리프레시 토큰을 삭제해 토큰 재사용을 방지한다.
        refreshTokenRepository.deleteByMemberId(memberId);
    }

    @Transactional(readOnly = true)
    public String findUsername(String name, String phoneNumber) {
        // 아이디 찾기 유스케이스는 조회만 수행하므로 읽기 전용 트랜잭션으로 처리한다.
        return memberDomainService.findUsername(name, phoneNumber);
    }

    @Transactional
    public void resetPassword(String username, String email, String newPassword) {
        // 비밀번호 재설정은 계정 검증과 암호화 갱신을 포함하므로 쓰기 트랜잭션에서 실행한다.
        memberDomainService.resetPassword(username, email, newPassword);
    }

    // ============ 이메일 인증 기반 비밀번호 재설정 ============

    @Transactional
    public void sendVerificationCode(String email) {
        // 이메일로 등록된 회원을 조회한다.
        Member member = memberDomainService.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("등록되지 않은 이메일입니다."));

        // 6자리 인증 코드를 생성한다.
        String code = generateVerificationCode();

        // 만료 시간을 계산한다.
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(verificationCodeExpirationSeconds);

        // 이메일로 발송되는 인증 코드가 중복되지 않도록 기존 코드를 삭제한다.
        emailVerificationCodeRepository.deleteByMemberId(member.getId());

        // 새 인증 코드를 생성하고 저장한다.
        EmailVerificationCode verificationCode = EmailVerificationCode.create(
                member.getId(),
                code,
                expiresAt
        );
        emailVerificationCodeRepository.save(verificationCode);

        // 이메일로 인증 코드를 발송한다.
        emailService.sendVerificationCode(email, code);
    }

    @Transactional
    public String verifyCode(String code, String newPassword) {
        // 입력된 인증 코드가 존재하는지 확인한다.
        EmailVerificationCode verificationCode = emailVerificationCodeRepository.findByCode(code)
                .orElseThrow(() -> new BadRequestException("유효하지 않은 인증 코드입니다."));

        // 인증 코드가 만료되었는지 확인한다.
        if (verificationCode.isExpired()) {
            emailVerificationCodeRepository.delete(verificationCode);
            throw new BadRequestException("인증 코드가 만료되었습니다. 다시 발송받으세요.");
        }

        // 인증 코드가 이미 사용되었는지 확인한다.
        if (verificationCode.isVerified()) {
            throw new BadRequestException("이미 사용한 인증 코드입니다.");
        }

        // 인증 코드를 검증된 상태로 표시한다.
        verificationCode.verify();
        emailVerificationCodeRepository.save(verificationCode);

        // 비밀번호를 즉시 업데이트한다.
        Member member = memberDomainService.getById(verificationCode.getMemberId());
        memberDomainService.resetPassword(member.getUsername(), member.getEmail(), newPassword);

        // 임시 재설정 토큰을 생성해 반환한다.
        // 실제 환경에서는 이 토큰으로 비밀번호 재설정이 확인되었음을 기록할 수 있다.
        return "password-reset-confirmed";
    }

    // ============ 헬퍼 메서드 ============

    /**
     * 6자리 인증 코드 생성
     */
    private String generateVerificationCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000);
        return String.valueOf(code);
    }

    public record LoginResult(String accessToken, String refreshToken, Long memberId, String username, String role) {
    }

    public record TokenRefreshResult(String accessToken, String refreshToken) {
    }
}

