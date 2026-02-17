package kr.co.taskflowweb.domain.department.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.domain.department.dto.DepartmentCreateRequest;
import kr.co.taskflowweb.domain.department.dto.DepartmentResponse;
import kr.co.taskflowweb.domain.department.dto.DepartmentUpdateRequest;
import kr.co.taskflowweb.domain.department.service.DepartmentService;
import kr.co.taskflowweb.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;

    @PostMapping
    public ApiResponse<DepartmentResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody DepartmentCreateRequest request) {
        return ApiResponse.ok(departmentService.create(userDetails.getUsername(), request));
    }

    @GetMapping
    public ApiResponse<List<DepartmentResponse>> getAll() {
        return ApiResponse.ok(departmentService.getAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<DepartmentResponse> getById(@PathVariable Long id) {
        return ApiResponse.ok(departmentService.getById(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<DepartmentResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentUpdateRequest request) {
        return ApiResponse.ok(departmentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return ApiResponse.ok();
    }
}
