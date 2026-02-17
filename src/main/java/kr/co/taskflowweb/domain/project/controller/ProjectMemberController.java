package kr.co.taskflowweb.domain.project.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.domain.project.dto.ProjectMemberAddRequest;
import kr.co.taskflowweb.domain.project.dto.ProjectMemberResponse;
import kr.co.taskflowweb.domain.project.service.ProjectMemberService;
import kr.co.taskflowweb.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/members")
@RequiredArgsConstructor
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    @PostMapping
    public ApiResponse<ProjectMemberResponse> addMember(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ProjectMemberAddRequest request) {
        return ApiResponse.ok(projectMemberService.addMember(projectId, userDetails.getUsername(), request));
    }

    @GetMapping
    public ApiResponse<List<ProjectMemberResponse>> getMembers(@PathVariable Long projectId) {
        return ApiResponse.ok(projectMemberService.getMembers(projectId));
    }

    @DeleteMapping("/{memberId}")
    public ApiResponse<Void> removeMember(
            @PathVariable Long projectId,
            @PathVariable Long memberId,
            @AuthenticationPrincipal UserDetails userDetails) {
        projectMemberService.removeMember(projectId, memberId, userDetails.getUsername());
        return ApiResponse.ok();
    }
}
