package com.shopingmall.domain.auth.service;

import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.repository.MemberRepository;
import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MemberDomainService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Member signUp(String username, String rawPassword, String name, String email, String phoneNumber) {
        // 회원가입 시 필수 입력값을 먼저 검증하여 비어 있는 계정 데이터가 저장되지 않도록 방어한다.
        validateSignupInput(username, rawPassword, name, email, phoneNumber);

        // 로그인 ID와 이메일은 고유해야 하므로 중복 체크를 통해 계정 식별 충돌을 사전에 차단한다.
        if (memberRepository.existsByUsername(username)) {
            throw new BadRequestException("이미 사용 중인 아이디입니다.");
        }
        if (memberRepository.existsByEmail(email)) {
            throw new BadRequestException("이미 가입된 이메일입니다.");
        }

        String encryptedPassword = passwordEncoder.encode(rawPassword);
        Member member = Member.createUser(username.trim(), encryptedPassword, name.trim(), email.trim(), phoneNumber.trim());
        return memberRepository.save(member);
    }

    @Transactional(readOnly = true)
    public Member login(String username, String rawPassword) {
        // 로그인은 계정 존재 여부와 비밀번호 일치 여부를 동시에 검증해야 하므로 순차 검증을 수행한다.
        if (isBlank(username) || isBlank(rawPassword)) {
            throw new BadRequestException("아이디와 비밀번호를 모두 입력해 주세요.");
        }

        Member member = memberRepository.findByUsername(username.trim())
                .orElseThrow(() -> new NotFoundException("존재하지 않는 아이디입니다."));

        if (!passwordEncoder.matches(rawPassword, member.getPassword())) {
            throw new BadRequestException("비밀번호가 일치하지 않습니다.");
        }

        return member;
    }

    @Transactional(readOnly = true)
    public String findUsername(String name, String phoneNumber) {
        // 아이디 찾기는 본인 식별 정보(이름/전화번호)를 사용해 계정을 조회하는 단순 복구 절차다.
        if (isBlank(name) || isBlank(phoneNumber)) {
            throw new BadRequestException("이름과 전화번호를 모두 입력해 주세요.");
        }

        return memberRepository.findByNameAndPhoneNumber(name.trim(), phoneNumber.trim())
                .map(Member::getUsername)
                .orElseThrow(() -> new NotFoundException("일치하는 회원 정보를 찾을 수 없습니다."));
    }

    @Transactional
    public void resetPassword(String username, String email, String newRawPassword) {
        // 비밀번호 재설정은 계정 식별 정보 확인 후 새 비밀번호 정책을 검증하고 암호화 저장한다.
        if (isBlank(username) || isBlank(email) || isBlank(newRawPassword)) {
            throw new BadRequestException("아이디, 이메일, 새 비밀번호를 모두 입력해 주세요.");
        }
        if (newRawPassword.length() < 8) {
            throw new BadRequestException("비밀번호는 8자 이상이어야 합니다.");
        }

        Member member = memberRepository.findByUsernameAndEmail(username.trim(), email.trim())
                .orElseThrow(() -> new NotFoundException("회원 정보를 확인할 수 없습니다."));

        member.resetPassword(passwordEncoder.encode(newRawPassword));
    }

    @Transactional(readOnly = true)
    public Member getById(Long memberId) {
        // JWT 기반 인증 후 사용자 상세 정보 복원이 필요하므로 ID 기반 회원 조회 기능을 제공한다.
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new NotFoundException("회원 정보를 찾을 수 없습니다."));
    }

    @Transactional(readOnly = true)
    public Optional<Member> findByEmail(String email) {
        // 이메일 기반 회원 조회 기능을 제공한다 (비밀번호 초기화 등에서 사용).
        return memberRepository.findByEmail(email);
    }

    private void validateSignupInput(String username, String rawPassword, String name, String email, String phoneNumber) {
        if (isBlank(username) || isBlank(rawPassword) || isBlank(name) || isBlank(email) || isBlank(phoneNumber)) {
            throw new BadRequestException("회원가입 필수 항목이 누락되었습니다.");
        }
        if (rawPassword.length() < 8) {
            throw new BadRequestException("비밀번호는 8자 이상이어야 합니다.");
        }
        if (!email.contains("@")) {
            throw new BadRequestException("이메일 형식이 올바르지 않습니다.");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
