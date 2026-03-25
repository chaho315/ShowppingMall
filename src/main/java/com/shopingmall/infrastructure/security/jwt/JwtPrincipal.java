package com.shopingmall.infrastructure.security.jwt;

import com.shopingmall.domain.auth.model.MemberRole;

public record JwtPrincipal(
        Long memberId,
        String username,
        MemberRole role
) {
}
