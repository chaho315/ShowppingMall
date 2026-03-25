package com.shopingmall.domain.auth.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 이메일 인증 코드 엔티티
 * 비밀번호 초기화 시 이메일로 발송된 인증 코드를 관리한다.
 */
@Entity
@Table(name = "email_verification_codes")
public class EmailVerificationCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 회원 ID */
    @Column(nullable = false)
    private Long memberId;

    /** 인증 코드 (6자리 숫자) */
    @Column(nullable = false, length = 10, unique = true)
    private String code;

    /** 코드 만료 시간 */
    @Column(nullable = false)
    private LocalDateTime expiresAt;

    /** 검증 완료 시간 */
    @Column
    private LocalDateTime verifiedAt;

    /** 생성 시간 */
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public EmailVerificationCode() {}

    private EmailVerificationCode(Long memberId, String code, LocalDateTime expiresAt) {
        this.memberId = memberId;
        this.code = code;
        this.expiresAt = expiresAt;
        this.createdAt = LocalDateTime.now();
    }

    // ============ 팩토리 메서드 ============

    /**
     * 이메일 인증 코드 생성
     *
     * @param memberId 회원 ID
     * @param code 인증 코드 (6자리 숫자)
     * @param expiresAt 만료 시간
     * @return 생성된 이메일 인증 코드
     */
    public static EmailVerificationCode create(Long memberId, String code, LocalDateTime expiresAt) {
        return new EmailVerificationCode(memberId, code, expiresAt);
    }

    // ============ 비즈니스 로직 ============

    /**
     * 코드가 만료되었는지 확인
     *
     * @return 만료 여부 (true = 만료됨)
     */
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    /**
     * 코드가 이미 검증되었는지 확인
     *
     * @return 검증 완료 여부
     */
    public boolean isVerified() {
        return verifiedAt != null;
    }

    /**
     * 코드 검증 처리 (검증 완료 시간 기록)
     */
    public void verify() {
        this.verifiedAt = LocalDateTime.now();
    }

    // ============ Getter ============

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getCode() {
        return code;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
