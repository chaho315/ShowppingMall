package com.shopingmall.infrastructure.persistence.auth;

import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.repository.MemberRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaMemberRepository implements MemberRepository {

    private final SpringDataMemberJpaRepository springDataMemberJpaRepository;

    @Override
    public Member save(Member member) {
        return springDataMemberJpaRepository.save(member);
    }

    @Override
    public Optional<Member> findById(Long memberId) {
        return springDataMemberJpaRepository.findById(memberId);
    }

    @Override
    public Optional<Member> findByUsername(String username) {
        return springDataMemberJpaRepository.findByUsername(username);
    }

    @Override
    public Optional<Member> findByEmail(String email) {
        return springDataMemberJpaRepository.findByEmail(email);
    }

    @Override
    public Optional<Member> findByNameAndPhoneNumber(String name, String phoneNumber) {
        return springDataMemberJpaRepository.findByNameAndPhoneNumber(name, phoneNumber);
    }

    @Override
    public Optional<Member> findByUsernameAndEmail(String username, String email) {
        return springDataMemberJpaRepository.findByUsernameAndEmail(username, email);
    }

    @Override
    public boolean existsByUsername(String username) {
        return springDataMemberJpaRepository.existsByUsername(username);
    }

    @Override
    public boolean existsByEmail(String email) {
        return springDataMemberJpaRepository.existsByEmail(email);
    }
}
