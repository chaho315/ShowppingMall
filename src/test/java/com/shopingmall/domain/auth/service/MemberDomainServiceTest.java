package com.shopingmall.domain.auth.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.repository.MemberRepository;
import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@DisplayName("MemberDomainService 단위 테스트")
@ExtendWith(MockitoExtension.class)
public class MemberDomainServiceTest {

    @Mock
    private MemberRepository memberRepository;

    private PasswordEncoder passwordEncoder;
    private MemberDomainService memberDomainService;

    @BeforeEach
    public void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        memberDomainService = new MemberDomainService(memberRepository, passwordEncoder);
    }

    // ============ signUp 테스트 ============

    @Test
    @DisplayName("회원가입 성공 - 정상적인 입력 데이터로 새 회원이 저장된다")
    public void testSignUpSuccess() {
        // Given: 모든 필수값이 정상적으로 입력됨
        String username = "newuser";
        String rawPassword = "Password123!";
        String name = "홍길동";
        String email = "user@example.com";
        String phoneNumber = "010-1234-5678";

        when(memberRepository.existsByUsername(username)).thenReturn(false);
        when(memberRepository.existsByEmail(email)).thenReturn(false);

        Member savedMember = Member.createUser(
                username,
                passwordEncoder.encode(rawPassword),
                name,
                email,
                phoneNumber
        );
        when(memberRepository.save(any(Member.class))).thenReturn(savedMember);

        // When: 회원가입 요청
        Member result = memberDomainService.signUp(username, rawPassword, name, email, phoneNumber);

        // Then: 회원이 정상 저장되고 저장소에 save 메서드가 호출되어야 함
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo(username);
        assertThat(result.getEmail()).isEqualTo(email);
        verify(memberRepository, times(1)).save(any(Member.class));
    }

    @Test
    @DisplayName("회원가입 실패 - 중복된 아이디가 존재하면 예외 발생(400)")
    public void testSignUpFailedDuplicateUsername() {
        // Given: 이미 존재하는 아이디
        String username = "existingUser";
        when(memberRepository.existsByUsername(username)).thenReturn(true);

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> memberDomainService.signUp(
                username, "Password123!", "이름", "email@test.com", "010-1234-5678"
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("이미 사용 중인 아이디입니다");
    }

    @Test
    @DisplayName("회원가입 실패 - 중복된 이메일이 존재하면 예외 발생(400)")
    public void testSignUpFailedDuplicateEmail() {
        // Given: 이미 존재하는 이메일
        String username = "newuser";
        String email = "existing@test.com";
        when(memberRepository.existsByUsername(username)).thenReturn(false);
        when(memberRepository.existsByEmail(email)).thenReturn(true);

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> memberDomainService.signUp(
                username, "Password123!", "이름", email, "010-1234-5678"
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("이미 가입된 이메일입니다");
    }

    @Test
    @DisplayName("회원가입 실패 - 필수 입력값이 누락되면 예외 발생(400)")
    public void testSignUpFailedMissingInput() {
        // When & Then: 비어있는 아이디로 요청하면 BadRequestException
        assertThatThrownBy(() -> memberDomainService.signUp(
                "", "Password123!", "이름", "email@test.com", "010-1234-5678"
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("회원가입 필수 항목이 누락");
    }

    @Test
    @DisplayName("회원가입 실패 - 비밀번호가 8자 이상이 아니면 예외 발생(400)")
    public void testSignUpFailedShortPassword() {
        // When & Then: 8자 미만 비밀번호로 요청
        assertThatThrownBy(() -> memberDomainService.signUp(
                "newuser", "short1!", "이름", "email@test.com", "010-1234-5678"
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("비밀번호는 8자 이상");
    }

    @Test
    @DisplayName("회원가입 실패 - 이메일 형식이 잘못되면 예외 발생(400)")
    public void testSignUpFailedInvalidEmail() {
        // When & Then: @ 기호 없는 이메일로 요청
        assertThatThrownBy(() -> memberDomainService.signUp(
                "newuser", "Password123!", "이름", "invalidemail", "010-1234-5678"
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("이메일 형식이 올바르지");
    }

    // ============ login 테스트 ============

    @Test
    @DisplayName("로그인 성공 - 존재하는 회원의 정확한 비밀번호로 로그인된다")
    public void testLoginSuccess() {
        // Given: 저장된 회원 정보
        String username = "testuser";
        String rawPassword = "Password123!";
        String encryptedPassword = passwordEncoder.encode(rawPassword);

        Member member = Member.createUser(username, encryptedPassword, "테스트", "test@test.com", "010-1234-5678");
        member = Member.class.cast(setFieldValue(member, "id", 1L)); // ID 설정

        when(memberRepository.findByUsername(username)).thenReturn(Optional.of(member));

        // When: 로그인 요청
        Member result = memberDomainService.login(username, rawPassword);

        // Then: 회원이 정상 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo(username);
        verify(memberRepository, times(1)).findByUsername(username);
    }

    @Test
    @DisplayName("로그인 실패 - 존재하지 않는 아이디로 로그인 시도하면 예외 발생(404)")
    public void testLoginFailedUserNotFound() {
        // Given: 존재하지 않는 사용자
        when(memberRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> memberDomainService.login("nonexistent", "Password123!"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("존재하지 않는 아이디");
    }

    @Test
    @DisplayName("로그인 실패 - 비밀번호가 일치하지 않으면 예외 발생(400)")
    public void testLoginFailedWrongPassword() {
        // Given: 저장된 회원 정보
        String username = "testuser";
        String encryptedPassword = passwordEncoder.encode("CorrectPassword123!");

        Member member = Member.createUser(username, encryptedPassword, "테스트", "test@test.com", "010-1234-5678");
        when(memberRepository.findByUsername(username)).thenReturn(Optional.of(member));

        // When & Then: 잘못된 비밀번호로 로그인 시도
        assertThatThrownBy(() -> memberDomainService.login(username, "WrongPassword123!"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("비밀번호가 일치하지");
    }

    @Test
    @DisplayName("로그인 실패 - 아이디와 비밀번호가 빈 값이면 예외 발생(400)")
    public void testLoginFailedEmptyCredentials() {
        // When & Then: 빈 아이디로 로그인 시도
        assertThatThrownBy(() -> memberDomainService.login("", ""))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("아이디와 비밀번호를 모두 입력");
    }

    // ============ findUsername 테스트 ============

    @Test
    @DisplayName("아이디 찾기 성공 - 이름과 전화번호로 아이디를 조회한다")
    public void testFindUsernameSuccess() {
        // Given: 저장된 회원 정보
        String name = "홍길동";
        String phoneNumber = "010-1234-5678";
        String username = "testuser";

        Member member = Member.createUser(username, "encrypted", name, "test@test.com", phoneNumber);
        when(memberRepository.findByNameAndPhoneNumber(name, phoneNumber))
                .thenReturn(Optional.of(member));

        // When: 아이디 찾기 요청
        String result = memberDomainService.findUsername(name, phoneNumber);

        // Then: 아이디가 반환되어야 함
        assertThat(result).isEqualTo(username);
        verify(memberRepository, times(1)).findByNameAndPhoneNumber(name, phoneNumber);
    }

    @Test
    @DisplayName("아이디 찾기 실패 - 일치하는 회원이 없으면 예외 발생(404)")
    public void testFindUsernameNotFound() {
        // Given: 존재하지 않는 회원 정보
        when(memberRepository.findByNameAndPhoneNumber("없는사람", "010-0000-0000"))
                .thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> memberDomainService.findUsername("없는사람", "010-0000-0000"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("일치하는 회원 정보를 찾을 수 없");
    }

    @Test
    @DisplayName("아이디 찾기 실패 - 필수 입력값이 누락되면 예외 발생(400)")
    public void testFindUsernameFailedMissingInput() {
        // When & Then: 빈 이름으로 요청
        assertThatThrownBy(() -> memberDomainService.findUsername("", "010-1234-5678"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("이름과 전화번호를 모두 입력");
    }

    // ============ resetPassword 테스트 ============

    @Test
    @DisplayName("비밀번호 재설정 성공 - 회원 정보 확인 후 새 비밀번호로 갱신된다")
    public void testResetPasswordSuccess() {
        // Given: 저장된 회원 정보
        String username = "testuser";
        String email = "test@test.com";
        String newPassword = "NewPassword123!";

        Member member = Member.createUser(username, "oldEncrypted", "테스트", email, "010-1234-5678");
        when(memberRepository.findByUsernameAndEmail(username, email))
                .thenReturn(Optional.of(member));

        // When: 비밀번호 재설정 요청
        memberDomainService.resetPassword(username, email, newPassword);

        // Then: 저장소에서 조회되어야 하고 회원의 비밀번호가 변경되었음을 확인
        verify(memberRepository, times(1)).findByUsernameAndEmail(username, email);
        assertThat(passwordEncoder.matches(newPassword, member.getPassword())).isTrue();
    }

    @Test
    @DisplayName("비밀번호 재설정 실패 - 회원 정보를 찾을 수 없으면 예외 발생(404)")
    public void testResetPasswordFailedNotFound() {
        // Given: 존재하지 않는 회원
        when(memberRepository.findByUsernameAndEmail("nonexistent", "email@test.com"))
                .thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> memberDomainService.resetPassword(
                "nonexistent", "email@test.com", "NewPassword123!"
        )).isInstanceOf(NotFoundException.class)
                .hasMessageContaining("회원 정보를 확인할 수 없");
    }

    @Test
    @DisplayName("비밀번호 재설정 실패 - 새 비밀번호가 8자 미만이면 예외 발생(400)")
    public void testResetPasswordFailedShortPassword() {
        // When & Then: 8자 미만 비밀번호로 요청
        assertThatThrownBy(() -> memberDomainService.resetPassword(
                "user", "email@test.com", "short1!"
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("비밀번호는 8자 이상");
    }

    @Test
    @DisplayName("비밀번호 재설정 실패 - 필수 입력값이 누락되면 예외 발생(400)")
    public void testResetPasswordFailedMissingInput() {
        // When & Then: 빈 아이디로 요청
        assertThatThrownBy(() -> memberDomainService.resetPassword(
                "", "email@test.com", "NewPassword123!"
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("아이디, 이메일, 새 비밀번호를 모두 입력");
    }

    // ============ getById 테스트 ============

    @Test
    @DisplayName("회원 조회 성공 - ID로 회원을 조회하면 회원 정보가 반환된다")
    public void testGetByIdSuccess() {
        // Given: 저장된 회원
        Long memberId = 1L;
        Member member = Member.createUser("testuser", "encrypted", "테스트", "test@test.com", "010-1234-5678");
        when(memberRepository.findById(memberId)).thenReturn(Optional.of(member));

        // When: ID로 조회
        Member result = memberDomainService.getById(memberId);

        // Then: 회원 정보가 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("testuser");
    }

    @Test
    @DisplayName("회원 조회 실패 - 존재하지 않는 ID로 조회하면 예외 발생(404)")
    public void testGetByIdNotFound() {
        // Given: 존재하지 않는 ID
        when(memberRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> memberDomainService.getById(999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("회원 정보를 찾을 수 없");
    }

    // 헬퍼 메서드
    private Object setFieldValue(Object obj, String fieldName, Object value) {
        try {
            var field = obj.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(obj, value);
            return obj;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
