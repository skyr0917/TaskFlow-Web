package kr.co.taskflowweb.domain.user.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.global.common.ApiResponse;
import kr.co.taskflowweb.domain.user.dto.PasswordChangeRequest;
import kr.co.taskflowweb.domain.user.dto.UserResponse;
import kr.co.taskflowweb.domain.user.dto.UserUpdateRequest;
import kr.co.taskflowweb.domain.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ApiResponse<UserResponse> getMyProfile(@AuthenticationPrincipal UserDetails userDetails) {
        return ApiResponse.ok(userService.getCurrentUser(userDetails.getUsername()));
    }

    @PutMapping("/me")
    public ApiResponse<UserResponse> updateMyProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody UserUpdateRequest request) {
        return ApiResponse.ok(userService.updateUser(userDetails.getUsername(), request));
    }

    @PatchMapping("/me/password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody PasswordChangeRequest request) {
        userService.changePassword(userDetails.getUsername(), request.currentPassword(), request.newPassword());
        return ApiResponse.ok();
    }
}
