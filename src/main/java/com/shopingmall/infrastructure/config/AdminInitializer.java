package com.shopingmall.infrastructure.config;

import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class AdminInitializer {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public CommandLineRunner initAdmin() {
        return args -> {
            // admin 계정이 없으면 자동 생성
            if (memberRepository.findByUsername("admin").isEmpty()) {
                String encryptedPassword = passwordEncoder.encode("admin");
                Member admin = Member.createAdmin("admin", encryptedPassword, "관리자", "admin@shopingmall.com", "010-0000-0000");
                memberRepository.save(admin);
                System.out.println("✅ Admin 계정이 생성되었습니다. (ID: admin, PW: admin)");
            } else {
                System.out.println("ℹ️  Admin 계정이 이미 존재합니다.");
            }
        };
    }
}
