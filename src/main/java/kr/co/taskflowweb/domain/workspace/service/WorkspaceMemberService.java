package kr.co.taskflowweb.domain.workspace.service;

import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.domain.user.repository.UserRepository;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceMemberInviteRequest;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceMemberResponse;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceMemberRoleChangeRequest;
import kr.co.taskflowweb.domain.workspace.entity.Workspace;
import kr.co.taskflowweb.domain.workspace.entity.WorkspaceMember;
import kr.co.taskflowweb.domain.workspace.entity.WorkspaceRole;
import kr.co.taskflowweb.domain.workspace.repository.WorkspaceMemberRepository;
import kr.co.taskflowweb.domain.workspace.repository.WorkspaceRepository;
import kr.co.taskflowweb.global.error.BusinessException;
import kr.co.taskflowweb.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceMemberService {

    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;

    @Transactional
    public WorkspaceMemberResponse invite(Long workspaceId, String currentEmail, WorkspaceMemberInviteRequest request) {
        validateWorkspaceAdmin(workspaceId, currentEmail);

        Workspace workspace = workspaceRepository.findByIdAndDeletedFalse(workspaceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKSPACE_NOT_FOUND));

        User invitee = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, invitee.getId())) {
            throw new BusinessException(ErrorCode.ALREADY_WORKSPACE_MEMBER);
        }

        WorkspaceMember member = WorkspaceMember.builder()
                .workspace(workspace)
                .user(invitee)
                .role(request.role())
                .build();

        return WorkspaceMemberResponse.from(workspaceMemberRepository.save(member));
    }

    public List<WorkspaceMemberResponse> getMembers(Long workspaceId) {
        return workspaceMemberRepository.findAllByWorkspaceId(workspaceId).stream()
                .map(WorkspaceMemberResponse::from)
                .toList();
    }

    @Transactional
    public WorkspaceMemberResponse changeRole(Long workspaceId, Long memberId, String currentEmail,
                                               WorkspaceMemberRoleChangeRequest request) {
        validateWorkspaceAdmin(workspaceId, currentEmail);

        WorkspaceMember member = workspaceMemberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKSPACE_MEMBER_NOT_FOUND));

        member.changeRole(request.role());
        return WorkspaceMemberResponse.from(member);
    }

    @Transactional
    public void removeMember(Long workspaceId, Long memberId, String currentEmail) {
        validateWorkspaceAdmin(workspaceId, currentEmail);

        WorkspaceMember member = workspaceMemberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKSPACE_MEMBER_NOT_FOUND));

        Workspace workspace = workspaceRepository.findByIdAndDeletedFalse(workspaceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKSPACE_NOT_FOUND));

        if (workspace.getOwner().getId().equals(member.getUser().getId())) {
            throw new BusinessException(ErrorCode.CANNOT_REMOVE_OWNER);
        }

        workspaceMemberRepository.delete(member);
    }

    private void validateWorkspaceAdmin(Long workspaceId, String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        WorkspaceMember member = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, user.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKSPACE_MEMBER_NOT_FOUND));
        if (member.getRole() != WorkspaceRole.ADMIN) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
    }
}
