package com.shopingmall.infrastructure.email;

import com.shopingmall.application.auth.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Mock 이메일 서비스 구현
 * 개발 환경에서는 실제 이메일을 보내지 않고 로그로만 기록한다.
 */
@Service
public class MockEmailService implements EmailService {

    private static final Logger logger = LoggerFactory.getLogger(MockEmailService.class);

    @Override
    public void sendVerificationCode(String email, String code) {
        logger.info("===== 이메일 인증 코드 발송 (모의) =====");
        logger.info("수신자: {}", email);
        logger.info("인증코드: {}", code);
        logger.info("유효시간: 5분");
        logger.info("==========================================");
    }

    @Override
    public void sendPasswordResetNotification(String email, String username, String resetLink) {
        logger.info("===== 비밀번호 초기화 안내 (모의) =====");
        logger.info("수신자: {}", email);
        logger.info("사용자: {}", username);
        logger.info("초기화링크: {}", resetLink);
        logger.info("==========================================");
    }
}
