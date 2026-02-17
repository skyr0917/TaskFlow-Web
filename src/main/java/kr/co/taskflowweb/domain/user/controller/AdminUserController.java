package kr.co.taskflowweb.domain.user.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.domain.project.dto.ProjectResponse;
import kr.co.taskflowweb.domain.user.dto.AdminUserCreateRequest;
import kr.co.taskflowweb.domain.user.dto.AdminUserListResponse;
import kr.co.taskflowweb.domain.user.service.AdminUserService;
import kr.co.taskflowweb.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @PostMapping
    public ApiResponse<AdminUserListResponse> create(
            @Valid @RequestBody AdminUserCreateRequest request) {
        return ApiResponse.ok(adminUserService.createUser(request));
    }

    @GetMapping
    public ApiResponse<List<AdminUserListResponse>> getAll() {
        return ApiResponse.ok(adminUserService.getAllUsers());
    }

    @PutMapping("/{id}")
    public ApiResponse<AdminUserListResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AdminUserCreateRequest request) {
        return ApiResponse.ok(adminUserService.updateUser(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deactivate(@PathVariable Long id) {
        adminUserService.deactivateUser(id);
        return ApiResponse.ok();
    }

    @GetMapping("/{id}/projects")
    public ApiResponse<List<ProjectResponse>> getUserProjects(@PathVariable Long id) {
        return ApiResponse.ok(adminUserService.getUserProjects(id));
    }
}
