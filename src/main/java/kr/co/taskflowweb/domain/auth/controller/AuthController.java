package kr.co.taskflowweb.domain.auth.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.domain.auth.dto.LoginRequest;
import kr.co.taskflowweb.domain.auth.dto.SignupRequest;
import kr.co.taskflowweb.domain.auth.dto.TokenRefreshRequest;
import kr.co.taskflowweb.domain.auth.dto.TokenResponse;
import kr.co.taskflowweb.domain.auth.service.AuthService;
import kr.co.taskflowweb.domain.user.dto.UserResponse;
import kr.co.taskflowweb.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    public ApiResponse<UserResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ApiResponse.ok(authService.signup(request), "회원가입이 완료되었습니다.");
    }

    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody TokenRefreshRequest request) {
        authService.logout(request);
        return ApiResponse.ok();
    }
}
