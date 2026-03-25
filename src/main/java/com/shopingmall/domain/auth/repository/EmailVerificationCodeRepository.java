package com.shopingmall.domain.auth.repository;

import com.shopingmall.domain.auth.model.EmailVerificationCode;
import java.util.Optional;

/**
 * 이메일 인증 코드 저장소 (도메인 인터페이스)
 * 이메일 인증 코드의 영속성 관리를 추상화한다.
 */
public interface EmailVerificationCodeRepository {

    /**
     * 이메일 인증 코드 저장
     *
     * @param verificationCode 저장할 인증 코드
     * @return 저장된 인증 코드
     */
    EmailVerificationCode save(EmailVerificationCode verificationCode);

    /**
     * 코드로 인증 코드 조회
     *
     * @param code 인증 코드
     * @return 인증 코드 Optional
     */
    Optional<EmailVerificationCode> findByCode(String code);

    /**
     * 회원 ID로 최신 인증 코드 조회
     *
     * @param memberId 회원 ID
     * @return 인증 코드 Optional
     */
    Optional<EmailVerificationCode> findLatestByMemberId(Long memberId);

    /**
     * 인증 코드 삭제
     *
     * @param verificationCode 삭제할 인증 코드
     */
    void delete(EmailVerificationCode verificationCode);

    /**
     * 회원 ID로 인증 코드 삭제 (모든 코드)
     *
     * @param memberId 회원 ID
     */
    void deleteByMemberId(Long memberId);
}
