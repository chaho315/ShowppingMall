package com.shopingmall.infrastructure.persistence.auth;

import com.shopingmall.domain.auth.model.RefreshToken;
import com.shopingmall.domain.auth.repository.RefreshTokenRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaRefreshTokenRepository implements RefreshTokenRepository {

    private final SpringDataRefreshTokenJpaRepository springDataRefreshTokenJpaRepository;

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
        return springDataRefreshTokenJpaRepository.save(refreshToken);
    }

    @Override
    public Optional<RefreshToken> findByToken(String token) {
        return springDataRefreshTokenJpaRepository.findByToken(token);
    }

    @Override
    public Optional<RefreshToken> findByMemberId(Long memberId) {
        return springDataRefreshTokenJpaRepository.findByMemberId(memberId);
    }

    @Override
    public void deleteByMemberId(Long memberId) {
        springDataRefreshTokenJpaRepository.deleteByMemberId(memberId);
    }

    @Override
    public void delete(RefreshToken refreshToken) {
        springDataRefreshTokenJpaRepository.delete(refreshToken);
    }
}
