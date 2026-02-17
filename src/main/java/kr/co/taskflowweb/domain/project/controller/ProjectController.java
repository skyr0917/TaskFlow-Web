package kr.co.taskflowweb.domain.project.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.global.common.ApiResponse;
import kr.co.taskflowweb.domain.project.dto.ProjectCreateRequest;
import kr.co.taskflowweb.domain.project.dto.ProjectResponse;
import kr.co.taskflowweb.domain.project.dto.ProjectUpdateRequest;
import kr.co.taskflowweb.domain.project.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping("/api/v1/workspaces/{workspaceId}/projects")
    public ApiResponse<ProjectResponse> create(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ProjectCreateRequest request) {
        return ApiResponse.ok(projectService.create(workspaceId, userDetails.getUsername(), request));
    }

    @GetMapping("/api/v1/workspaces/{workspaceId}/projects")
    public ApiResponse<List<ProjectResponse>> getProjectsByWorkspace(@PathVariable Long workspaceId) {
        return ApiResponse.ok(projectService.getProjectsByWorkspace(workspaceId));
    }

    @GetMapping("/api/v1/projects/{id}")
    public ApiResponse<ProjectResponse> getProject(@PathVariable Long id) {
        return ApiResponse.ok(projectService.getProject(id));
    }

    @PutMapping("/api/v1/projects/{id}")
    public ApiResponse<ProjectResponse> update(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ProjectUpdateRequest request) {
        return ApiResponse.ok(projectService.update(id, userDetails.getUsername(), request));
    }

    @DeleteMapping("/api/v1/projects/{id}")
    public ApiResponse<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        projectService.delete(id, userDetails.getUsername());
        return ApiResponse.ok();
    }
}
