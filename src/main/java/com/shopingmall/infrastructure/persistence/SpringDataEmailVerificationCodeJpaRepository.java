package com.shopingmall.infrastructure.persistence;

import com.shopingmall.domain.auth.model.EmailVerificationCode;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 이메일 인증 코드 Spring Data JPA 저장소
 */
public interface SpringDataEmailVerificationCodeJpaRepository
        extends JpaRepository<EmailVerificationCode, Long> {

    /**
     * 코드로 인증 코드 조회
     */
    Optional<EmailVerificationCode> findByCode(String code);

    /**
     * 회원 ID로 최신 인증 코드 조회 (생성 시간 기준 내림차순)
     */
    @Query(
            value = "SELECT * FROM email_verification_codes WHERE member_id = :memberId ORDER BY created_at DESC LIMIT 1",
            nativeQuery = true
    )
    Optional<EmailVerificationCode> findLatestByMemberId(@Param("memberId") Long memberId);

    /**
     * 회원 ID로 모든 인증 코드 삭제
     */
    long deleteByMemberId(Long memberId);
}
