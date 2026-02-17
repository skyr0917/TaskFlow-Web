package kr.co.taskflowweb.domain.project.service;

import kr.co.taskflowweb.domain.project.dto.ProjectMemberAddRequest;
import kr.co.taskflowweb.domain.project.dto.ProjectMemberResponse;
import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.project.entity.ProjectMember;
import kr.co.taskflowweb.domain.project.entity.ProjectRole;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import kr.co.taskflowweb.domain.project.repository.ProjectMemberRepository;
import kr.co.taskflowweb.domain.project.repository.ProjectRepository;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.domain.user.repository.UserRepository;
import kr.co.taskflowweb.domain.workspace.repository.WorkspaceMemberRepository;
import kr.co.taskflowweb.global.error.BusinessException;
import kr.co.taskflowweb.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectMemberService {

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;

    @Transactional
    public ProjectMemberResponse addMember(Long projectId, String currentEmail, ProjectMemberAddRequest request) {
        User currentUser = getUserByEmail(currentEmail);
        validateProjectAdmin(projectId, currentUser.getId());

        Project project = projectRepository.findByIdAndStatusNot(projectId, ProjectStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        User targetUser = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (!workspaceMemberRepository.existsByWorkspaceIdAndUserId(
                project.getWorkspace().getId(), targetUser.getId())) {
            throw new BusinessException(ErrorCode.NOT_WORKSPACE_MEMBER);
        }

        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, targetUser.getId())) {
            throw new BusinessException(ErrorCode.ALREADY_PROJECT_MEMBER);
        }

        ProjectMember member = ProjectMember.builder()
                .project(project)
                .user(targetUser)
                .role(request.role())
                .build();

        return ProjectMemberResponse.from(projectMemberRepository.save(member));
    }

    public List<ProjectMemberResponse> getMembers(Long projectId) {
        return projectMemberRepository.findAllByProjectId(projectId).stream()
                .map(ProjectMemberResponse::from)
                .toList();
    }

    @Transactional
    public void removeMember(Long projectId, Long memberId, String currentEmail) {
        User currentUser = getUserByEmail(currentEmail);
        validateProjectAdmin(projectId, currentUser.getId());

        ProjectMember member = projectMemberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_MEMBER_NOT_FOUND));

        projectMemberRepository.delete(member);
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private void validateProjectAdmin(Long projectId, Long userId) {
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_MEMBER_NOT_FOUND));
        if (member.getRole() != ProjectRole.ADMIN) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
    }
}
