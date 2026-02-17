package kr.co.taskflowweb.domain.workspace.service;

import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.domain.user.repository.UserRepository;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceCreateRequest;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceResponse;
import kr.co.taskflowweb.domain.workspace.dto.WorkspaceUpdateRequest;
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
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;

    @Transactional
    public WorkspaceResponse create(String email, WorkspaceCreateRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        Workspace workspace = Workspace.builder()
                .name(request.name())
                .description(request.description())
                .owner(user)
                .build();
        workspaceRepository.save(workspace);

        WorkspaceMember ownerMember = WorkspaceMember.builder()
                .workspace(workspace)
                .user(user)
                .role(WorkspaceRole.ADMIN)
                .build();
        workspaceMemberRepository.save(ownerMember);

        return WorkspaceResponse.from(workspace);
    }

    public List<WorkspaceResponse> getMyWorkspaces(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        return workspaceRepository.findAllByMemberUserId(user.getId()).stream()
                .map(WorkspaceResponse::from)
                .toList();
    }

    public WorkspaceResponse getWorkspace(Long workspaceId) {
        Workspace workspace = workspaceRepository.findByIdAndDeletedFalse(workspaceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKSPACE_NOT_FOUND));
        return WorkspaceResponse.from(workspace);
    }

    @Transactional
    public WorkspaceResponse update(Long workspaceId, String email, WorkspaceUpdateRequest request) {
        Workspace workspace = workspaceRepository.findByIdAndDeletedFalse(workspaceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKSPACE_NOT_FOUND));
        validateWorkspaceAdmin(workspaceId, email);
        workspace.update(request.name(), request.description());
        return WorkspaceResponse.from(workspace);
    }

    @Transactional
    public void delete(Long workspaceId, String email) {
        Workspace workspace = workspaceRepository.findByIdAndDeletedFalse(workspaceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKSPACE_NOT_FOUND));
        validateWorkspaceAdmin(workspaceId, email);
        workspace.softDelete();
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
