package com.shopingmall.infrastructure.config;

import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.model.MemberRole;
import com.shopingmall.domain.product.model.Product;
import com.shopingmall.infrastructure.persistence.auth.SpringDataMemberJpaRepository;
import com.shopingmall.infrastructure.persistence.product.SpringDataProductJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final SpringDataMemberJpaRepository memberRepository;
    private final SpringDataProductJpaRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // 초기 실행 시 테스트 계정과 샘플 상품을 넣어 API/화면 검증을 빠르게 진행할 수 있게 한다.
        if (memberRepository.count() == 0) {
            Member admin = Member.createAdmin(
                    "admin",
                    passwordEncoder.encode("Admin1234!"),
                    "관리자",
                    "admin@shop.com",
                    "010-0000-0000"
            );
            Member user = Member.createUser(
                    "user1",
                    passwordEncoder.encode("User1234!"),
                    "홍길동",
                    "user1@shop.com",
                    "010-1111-1111"
            );
            memberRepository.save(admin);
            memberRepository.save(user);
        }

        if (productRepository.count() == 0) {
            productRepository.save(Product.create("오버핏 반팔 티셔츠", 29000, 120));
            productRepository.save(Product.create("와이드 데님 팬츠", 59000, 80));
            productRepository.save(Product.create("코튼 셔츠", 45000, 70));
        }
    }
}
