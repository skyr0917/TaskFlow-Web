package kr.co.taskflowweb.domain.project.service;

import kr.co.taskflowweb.domain.project.dto.ProjectCreateRequest;
import kr.co.taskflowweb.domain.project.dto.ProjectResponse;
import kr.co.taskflowweb.domain.project.dto.ProjectUpdateRequest;
import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.project.entity.ProjectMember;
import kr.co.taskflowweb.domain.project.entity.ProjectRole;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import kr.co.taskflowweb.domain.project.repository.ProjectMemberRepository;
import kr.co.taskflowweb.domain.project.repository.ProjectRepository;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.domain.user.repository.UserRepository;
import kr.co.taskflowweb.domain.workspace.entity.Workspace;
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
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;

    @Transactional
    public ProjectResponse create(Long workspaceId, String email, ProjectCreateRequest request) {
        User user = getUserByEmail(email);
        validateWorkspaceMembership(workspaceId, user.getId());

        Workspace workspace = workspaceRepository.findByIdAndDeletedFalse(workspaceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKSPACE_NOT_FOUND));

        Project project = Project.builder()
                .name(request.name())
                .description(request.description())
                .workspace(workspace)
                .build();
        projectRepository.save(project);

        ProjectMember projectMember = ProjectMember.builder()
                .project(project)
                .user(user)
                .role(ProjectRole.ADMIN)
                .build();
        projectMemberRepository.save(projectMember);

        return ProjectResponse.from(project);
    }

    public List<ProjectResponse> getProjectsByWorkspace(Long workspaceId) {
        return projectRepository.findAllByWorkspaceIdAndStatusNot(workspaceId, ProjectStatus.DELETED).stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse getProject(Long projectId) {
        Project project = projectRepository.findByIdAndStatusNot(projectId, ProjectStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));
        return ProjectResponse.from(project);
    }

    @Transactional
    public ProjectResponse update(Long projectId, String email, ProjectUpdateRequest request) {
        User user = getUserByEmail(email);
        Project project = projectRepository.findByIdAndStatusNot(projectId, ProjectStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));
        validateProjectAdmin(projectId, user.getId());
        project.update(request.name(), request.description());
        return ProjectResponse.from(project);
    }

    @Transactional
    public void delete(Long projectId, String email) {
        User user = getUserByEmail(email);
        Project project = projectRepository.findByIdAndStatusNot(projectId, ProjectStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));
        validateProjectAdmin(projectId, user.getId());
        project.softDelete();
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private void validateWorkspaceMembership(Long workspaceId, Long userId) {
        if (!workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new BusinessException(ErrorCode.NOT_WORKSPACE_MEMBER);
        }
    }

    private void validateProjectAdmin(Long projectId, Long userId) {
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_MEMBER_NOT_FOUND));
        if (member.getRole() != ProjectRole.ADMIN) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
    }
}
