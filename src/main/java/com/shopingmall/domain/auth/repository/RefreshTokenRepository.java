package com.shopingmall.domain.auth.repository;

import com.shopingmall.domain.auth.model.RefreshToken;
import java.util.Optional;

public interface RefreshTokenRepository {

    RefreshToken save(RefreshToken refreshToken);

    Optional<RefreshToken> findByToken(String token);

    Optional<RefreshToken> findByMemberId(Long memberId);

    void deleteByMemberId(Long memberId);

    void delete(RefreshToken refreshToken);
}
