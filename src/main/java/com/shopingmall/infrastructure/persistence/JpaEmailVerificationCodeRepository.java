package com.shopingmall.infrastructure.persistence;

import com.shopingmall.domain.auth.model.EmailVerificationCode;
import com.shopingmall.domain.auth.repository.EmailVerificationCodeRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * 이메일 인증 코드 저장소 어댑터
 * 도메인 인터페이스를 Spring Data JPA로 구현한다.
 */
@Repository
public class JpaEmailVerificationCodeRepository implements EmailVerificationCodeRepository {

    private final SpringDataEmailVerificationCodeJpaRepository springDataRepository;

    public JpaEmailVerificationCodeRepository(
            SpringDataEmailVerificationCodeJpaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public EmailVerificationCode save(EmailVerificationCode verificationCode) {
        return springDataRepository.save(verificationCode);
    }

    @Override
    public Optional<EmailVerificationCode> findByCode(String code) {
        return springDataRepository.findByCode(code);
    }

    @Override
    public Optional<EmailVerificationCode> findLatestByMemberId(Long memberId) {
        return springDataRepository.findLatestByMemberId(memberId);
    }

    @Override
    public void delete(EmailVerificationCode verificationCode) {
        springDataRepository.delete(verificationCode);
    }

    @Override
    public void deleteByMemberId(Long memberId) {
        springDataRepository.deleteByMemberId(memberId);
    }
}
