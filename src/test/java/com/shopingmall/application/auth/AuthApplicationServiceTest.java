package com.shopingmall.application.auth;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.model.MemberRole;
import com.shopingmall.domain.auth.service.MemberDomainService;
import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import com.shopingmall.infrastructure.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@DisplayName("AuthApplicationService 단위 테스트")
@ExtendWith(MockitoExtension.class)
public class AuthApplicationServiceTest {

    @Mock
    private MemberDomainService memberDomainService;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    private AuthApplicationService authApplicationService;

    @BeforeEach
    public void setUp() {
        authApplicationService = new AuthApplicationService(memberDomainService, jwtTokenProvider);
    }

    // ============ signUp 테스트 ============

    @Test
    @DisplayName("회원가입 성공 - 도메인 서비스에 위임하여 새 회원이 생성된다")
    public void testSignUpSuccess() {
        // Given: 회원가입 정보
        String username = "newuser";
        String password = "Password123!";
        String name = "홍길동";
        String email = "user@example.com";
        String phoneNumber = "010-1234-5678";

        Member newMember = Member.createUser(username, "encrypted", name, email, phoneNumber);
        when(memberDomainService.signUp(username, password, name, email, phoneNumber))
                .thenReturn(newMember);

        // When: 회원가입 요청
        Member result = authApplicationService.signUp(username, password, name, email, phoneNumber);

        // Then: 회원이 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo(username);
        verify(memberDomainService, times(1)).signUp(username, password, name, email, phoneNumber);
    }

    @Test
    @DisplayName("회원가입 실패 - 도메인 검증 실패 시 예외가 전파된다(400)")
    public void testSignUpFailedDuplicateUser() {
        // Given: 중복 회원 검증 실패
        when(memberDomainService.signUp(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new BadRequestException("이미 사용 중인 아이디입니다"));

        // When & Then: BadRequestException이 전파됨
        assertThatThrownBy(() -> authApplicationService.signUp(
                "duplicate", "Password123!", "이름", "email@test.com", "010-1234-5678"
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("이미 사용 중");
    }

    // ============ login 테스트 ============

    @Test
    @DisplayName("로그인 성공 - 회원 인증 후 JWT 토큰과 회원 정보를 포함한 결과를 반환한다")
    public void testLoginSuccess() {
        // Given: 저장된 회원 정보
        String username = "testuser";
        String password = "Password123!";

        Member member = Member.createUser(username, "encrypted", "테스트", "test@test.com", "010-1234-5678");
        member = setMemberId(member, 1L);

        String token = "jwt.token.here";
        when(memberDomainService.login(username, password)).thenReturn(member);
        when(jwtTokenProvider.createAccessToken(member.getId(), member.getUsername(), member.getRole().name()))
                .thenReturn(token);

        // When: 로그인 요청
        AuthApplicationService.LoginResult result = authApplicationService.login(username, password);

        // Then: JWT 토큰과 회원 정보가 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result.accessToken()).isEqualTo(token);
        assertThat(result.memberId()).isEqualTo(1L);
        assertThat(result.username()).isEqualTo(username);
        assertThat(result.role()).isEqualTo(MemberRole.USER.name());
        verify(memberDomainService, times(1)).login(username, password);
        verify(jwtTokenProvider, times(1)).createAccessToken(anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("로그인 실패 - 존재하지 않는 사용자는 도메인 예외가 전파된다(404)")
    public void testLoginFailedUserNotFound() {
        // Given: 존재하지 않는 사용자
        when(memberDomainService.login(anyString(), anyString()))
                .thenThrow(new NotFoundException("존재하지 않는 아이디입니다"));

        // When & Then: NotFoundException이 전파됨
        assertThatThrownBy(() -> authApplicationService.login("nonexistent", "Password123!"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("존재하지 않는");
    }

    @Test
    @DisplayName("로그인 실패 - 비밀번호 불일치는 도메인 예외가 전파된다(400)")
    public void testLoginFailedWrongPassword() {
        // Given: 비밀번호 불일치
        when(memberDomainService.login(anyString(), anyString()))
                .thenThrow(new BadRequestException("비밀번호가 일치하지 않습니다"));

        // When & Then: BadRequestException이 전파됨
        assertThatThrownBy(() -> authApplicationService.login("user", "WrongPassword123!"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("비밀번호가 일치하지");
    }

    // ============ findUsername 테스트 ============

    @Test
    @DisplayName("아이디 찾기 성공 - 회원 정보로 아이디를 조회한다")
    public void testFindUsernameSuccess() {
        // Given: 회원 정보
        String name = "홍길동";
        String phoneNumber = "010-1234-5678";
        String username = "testuser";

        when(memberDomainService.findUsername(name, phoneNumber)).thenReturn(username);

        // When: 아이디 찾기 요청
        String result = authApplicationService.findUsername(name, phoneNumber);

        // Then: 아이디가 반환되어야 함
        assertThat(result).isEqualTo(username);
        verify(memberDomainService, times(1)).findUsername(name, phoneNumber);
    }

    @Test
    @DisplayName("아이디 찾기 실패 - 일치하는 회원이 없으면 예외가 전파된다(404)")
    public void testFindUsernameFailedNotFound() {
        // Given: 일치하는 회원이 없음
        when(memberDomainService.findUsername(anyString(), anyString()))
                .thenThrow(new NotFoundException("일치하는 회원 정보를 찾을 수 없습니다"));

        // When & Then: NotFoundException이 전파됨
        assertThatThrownBy(() -> authApplicationService.findUsername("없는사람", "010-0000-0000"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("일치하는 회원 정보");
    }

    // ============ resetPassword 테스트 ============

    @Test
    @DisplayName("비밀번호 재설정 성공 - 도메인 서비스에 위임하여 비밀번호가 변경된다")
    public void testResetPasswordSuccess() {
        // Given: 재설정 정보
        String username = "testuser";
        String email = "test@test.com";
        String newPassword = "NewPassword123!";

        doNothing().when(memberDomainService).resetPassword(username, email, newPassword);

        // When: 비밀번호 재설정 요청
        authApplicationService.resetPassword(username, email, newPassword);

        // Then: 도메인 서비스가 호출되어야 함
        verify(memberDomainService, times(1)).resetPassword(username, email, newPassword);
    }

    @Test
    @DisplayName("비밀번호 재설정 실패 - 회원 정보 불일치는 예외가 전파된다(404)")
    public void testResetPasswordFailedNotFound() {
        // Given: 회원 정보 불일치
        doThrow(new NotFoundException("회원 정보를 확인할 수 없습니다"))
                .when(memberDomainService).resetPassword(anyString(), anyString(), anyString());

        // When & Then: NotFoundException이 전파됨
        assertThatThrownBy(() -> authApplicationService.resetPassword(
                "user", "wrong@email.com", "NewPassword123!"
        )).isInstanceOf(NotFoundException.class)
                .hasMessageContaining("회원 정보를 확인할 수 없");
    }

    @Test
    @DisplayName("비밀번호 재설정 실패 - 비밀번호 정책 위반은 예외가 전파된다(400)")
    public void testResetPasswordFailedInvalidPassword() {
        // Given: 비밀번호 정책 위반
        doThrow(new BadRequestException("비밀번호는 8자 이상이어야 합니다"))
                .when(memberDomainService).resetPassword(anyString(), anyString(), anyString());

        // When & Then: BadRequestException이 전파됨
        assertThatThrownBy(() -> authApplicationService.resetPassword(
                "user", "email@test.com", "short!"
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("비밀번호는 8자 이상");
    }

    // 헬퍼 메서드
    private Member setMemberId(Member member, Long id) {
        try {
            var field = Member.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(member, id);
            return member;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
