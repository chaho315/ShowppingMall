package com.shopingmall.application.auth;

/**
 * 이메일 서비스 인터페이스
 * 이메일 발송 기능을 추상화한다.
 */
public interface EmailService {

    /**
     * 이메일 인증 코드 발송
     *
     * @param email 수신자 이메일
     * @param code 인증 코드
     */
    void sendVerificationCode(String email, String code);

    /**
     * 비밀번호 초기화 안내 이메일 발송
     *
     * @param email 수신자 이메일
     * @param username 사용자명
     * @param resetLink 초기화 링크 (실제 구현 시 사용)
     */
    void sendPasswordResetNotification(String email, String username, String resetLink);
}
