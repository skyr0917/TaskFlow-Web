package kr.co.taskflowweb.domain.workspace.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.global.common.ApiResponse;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceCreateRequest;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceResponse;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceUpdateRequest;
import kr.co.taskflowweb.domain.workspace.service.WorkspaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workspaces")
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    @PostMapping
    public ApiResponse<WorkspaceResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody WorkspaceCreateRequest request) {
        return ApiResponse.ok(workspaceService.create(userDetails.getUsername(), request));
    }

    @GetMapping
    public ApiResponse<List<WorkspaceResponse>> getMyWorkspaces(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ApiResponse.ok(workspaceService.getMyWorkspaces(userDetails.getUsername()));
    }

    @GetMapping("/{id}")
    public ApiResponse<WorkspaceResponse> getWorkspace(@PathVariable Long id) {
        return ApiResponse.ok(workspaceService.getWorkspace(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<WorkspaceResponse> update(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody WorkspaceUpdateRequest request) {
        return ApiResponse.ok(workspaceService.update(id, userDetails.getUsername(), request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        workspaceService.delete(id, userDetails.getUsername());
        return ApiResponse.ok();
    }
}
