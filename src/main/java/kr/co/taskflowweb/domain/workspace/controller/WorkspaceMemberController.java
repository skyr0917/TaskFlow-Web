package kr.co.taskflowweb.domain.workspace.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceMemberInviteRequest;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceMemberResponse;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceMemberRoleChangeRequest;
import kr.co.taskflowweb.domain.workspace.service.WorkspaceMemberService;
import kr.co.taskflowweb.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workspaces/{workspaceId}/members")
@RequiredArgsConstructor
public class WorkspaceMemberController {

    private final WorkspaceMemberService workspaceMemberService;

    @PostMapping
    public ApiResponse<WorkspaceMemberResponse> invite(
            @PathVariable Long workspaceId,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody WorkspaceMemberInviteRequest request) {
        return ApiResponse.ok(workspaceMemberService.invite(workspaceId, userDetails.getUsername(), request));
    }

    @GetMapping
    public ApiResponse<List<WorkspaceMemberResponse>> getMembers(@PathVariable Long workspaceId) {
        return ApiResponse.ok(workspaceMemberService.getMembers(workspaceId));
    }

    @PutMapping("/{memberId}")
    public ApiResponse<WorkspaceMemberResponse> changeRole(
            @PathVariable Long workspaceId,
            @PathVariable Long memberId,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody WorkspaceMemberRoleChangeRequest request) {
        return ApiResponse.ok(workspaceMemberService.changeRole(workspaceId, memberId, userDetails.getUsername(), request));
    }

    @DeleteMapping("/{memberId}")
    public ApiResponse<Void> removeMember(
            @PathVariable Long workspaceId,
            @PathVariable Long memberId,
            @AuthenticationPrincipal UserDetails userDetails) {
        workspaceMemberService.removeMember(workspaceId, memberId, userDetails.getUsername());
        return ApiResponse.ok();
    }
}
