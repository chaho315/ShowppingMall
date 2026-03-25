package com.shopingmall.interfaces.web.auth;

import com.shopingmall.application.auth.AuthApplicationService;
import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.infrastructure.security.jwt.JwtPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "인증 관련 API")
public class AuthController {

    private final AuthApplicationService authApplicationService;

    @PostMapping("/signup")
    @Operation(summary = "회원가입", description = "새로운 사용자 계정을 생성합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "회원가입 성공"),
            @ApiResponse(responseCode = "400", description = "입력 값 검증 실패")
    })
    public ResponseEntity<SignupResponse> signup(@RequestBody SignupRequest request) {
        Member member = authApplicationService.signUp(
                request.username(),
                request.password(),
                request.name(),
                request.email(),
                request.phoneNumber()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SignupResponse(member.getId(), member.getUsername(), member.getEmail()));
    }

    @PostMapping("/login")
    @Operation(summary = "로그인", description = "사용자 인증 후 액세스 토큰과 리프레시 토큰을 발급합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "로그인 성공"),
            @ApiResponse(responseCode = "400", description = "아이디 또는 비밀번호 오류")
    })
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        AuthApplicationService.LoginResult result = authApplicationService.login(request.username(), request.password());
        return ResponseEntity.ok(new LoginResponse(
                result.accessToken(),
                result.refreshToken(),
                result.memberId(),
                result.username(),
                result.role()
        ));
    }

    @PostMapping("/refresh")
    @Operation(summary = "토큰 갱신", description = "리프레시 토큰으로 새로운 액세스 토큰을 발급합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "토큰 갱신 성공"),
            @ApiResponse(responseCode = "400", description = "유효하지 않은 리프레시 토큰")
    })
    public ResponseEntity<TokenRefreshResponse> refreshToken(@RequestBody RefreshTokenRequest request) {
        AuthApplicationService.TokenRefreshResult result = authApplicationService.refreshAccessToken(request.refreshToken());
        return ResponseEntity.ok(new TokenRefreshResponse(result.accessToken(), result.refreshToken()));
    }

    @PostMapping("/logout")
    @Operation(summary = "로그아웃", description = "사용자 로그아웃 및 리프레시 토큰 무효화")
    @SecurityRequirement(name = "Bearer Authentication")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "로그아웃 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패")
    })
    public ResponseEntity<Void> logout(@AuthenticationPrincipal JwtPrincipal principal) {
        authApplicationService.logout(principal.memberId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/find-username")
    @Operation(summary = "아이디 찾기", description = "이름과 전화번호로 아이디를 찾습니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "아이디 찾기 성공"),
            @ApiResponse(responseCode = "404", description = "매칭되는 사용자 없음")
    })
    public ResponseEntity<FindUsernameResponse> findUsername(@RequestBody FindUsernameRequest request) {
        String username = authApplicationService.findUsername(request.name(), request.phoneNumber());
        return ResponseEntity.ok(new FindUsernameResponse(username));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "비밀번호 재설정", description = "사용자명, 이메일, 새 비밀번호로 비밀번호를 재설정합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "비밀번호 재설정 성공"),
            @ApiResponse(responseCode = "404", description = "사용자를 찾을 수 없음")
    })
    public ResponseEntity<Void> resetPassword(@RequestBody ResetPasswordRequest request) {
        authApplicationService.resetPassword(request.username(), request.email(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    // ============ 이메일 인증 기반 비밀번호 재설정 ============

    @PostMapping("/send-verification-code")
    @Operation(summary = "인증 코드 발송", description = "이메일로 인증 코드를 발송합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "인증 코드 발송 성공"),
            @ApiResponse(responseCode = "404", description = "등록되지 않은 이메일")
    })
    public ResponseEntity<Void> sendVerificationCode(@RequestBody SendVerificationCodeRequest request) {
        authApplicationService.sendVerificationCode(request.email());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/verify-code")
    @Operation(summary = "인증 코드 검증", description = "인증 코드를 검증하고 비밀번호를 재설정합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "인증 코드 검증 성공"),
            @ApiResponse(responseCode = "400", description = "유효하지 않거나 만료된 인증 코드")
    })
    public ResponseEntity<VerifyCodeResponse> verifyCode(@RequestBody VerifyCodeRequest request) {
        String result = authApplicationService.verifyCode(request.code(), request.newPassword());
        return ResponseEntity.ok(new VerifyCodeResponse(result));
    }

    public record SignupRequest(String username, String password, String name, String email, String phoneNumber) {
    }

    public record SignupResponse(Long memberId, String username, String email) {
    }

    public record LoginRequest(String username, String password) {
    }

    public record LoginResponse(String accessToken, String refreshToken, Long memberId, String username, String role) {
    }

    public record RefreshTokenRequest(String refreshToken) {
    }

    public record TokenRefreshResponse(String accessToken, String refreshToken) {
    }

    public record FindUsernameRequest(String name, String phoneNumber) {
    }

    public record FindUsernameResponse(String username) {
    }

    public record ResetPasswordRequest(String username, String email, String newPassword) {
    }

    public record SendVerificationCodeRequest(String email) {
    }

    public record VerifyCodeRequest(String code, String newPassword) {
    }

    public record VerifyCodeResponse(String status) {
    }
}
