package kr.co.taskflowweb.domain.user.service;

import kr.co.taskflowweb.domain.department.entity.Department;
import kr.co.taskflowweb.domain.department.repository.DepartmentRepository;
import kr.co.taskflowweb.domain.project.dto.ProjectResponse;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import kr.co.taskflowweb.domain.project.repository.ProjectMemberRepository;
import kr.co.taskflowweb.domain.project.service.ProjectTemplateService;
import kr.co.taskflowweb.domain.user.dto.AdminUserCreateRequest;
import kr.co.taskflowweb.domain.user.dto.AdminUserListResponse;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.domain.user.repository.UserRepository;
import kr.co.taskflowweb.domain.workspace.entity.Workspace;
import kr.co.taskflowweb.domain.workspace.entity.WorkspaceMember;
import kr.co.taskflowweb.domain.workspace.entity.WorkspaceRole;
import kr.co.taskflowweb.domain.workspace.repository.WorkspaceMemberRepository;
import kr.co.taskflowweb.domain.workspace.repository.WorkspaceRepository;
import kr.co.taskflowweb.global.error.BusinessException;
import kr.co.taskflowweb.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminUserService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectTemplateService projectTemplateService;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AdminUserListResponse createUser(AdminUserCreateRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        Department department = null;
        if (request.departmentId() != null) {
            department = departmentRepository.findByIdAndDeletedFalse(request.departmentId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));
        }

        User user = User.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .name(request.name())
                .role(request.role())
                .department(department)
                .build();
        userRepository.save(user);

        // Create personal workspace
        Workspace personalWorkspace = Workspace.builder()
                .name(user.getName() + "의 워크스페이스")
                .description("개인 워크스페이스")
                .owner(user)
                .build();
        workspaceRepository.save(personalWorkspace);

        WorkspaceMember personalMember = WorkspaceMember.builder()
                .workspace(personalWorkspace)
                .user(user)
                .role(WorkspaceRole.ADMIN)
                .build();
        workspaceMemberRepository.save(personalMember);

        projectTemplateService.createUserPersonalProjects(user, personalWorkspace);

        // Add to department workspace if department assigned
        if (department != null) {
            addUserToDepartmentWorkspace(user, department);
        }

        return AdminUserListResponse.from(user);
    }

    @Transactional
    public AdminUserListResponse updateUser(Long userId, AdminUserCreateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        user.updateProfile(request.name(), null, null);

        if (request.departmentId() != null) {
            Department department = departmentRepository.findByIdAndDeletedFalse(request.departmentId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));
            user.updateDepartment(department);
        }

        return AdminUserListResponse.from(user);
    }

    @Transactional
    public void deactivateUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        user.deactivate();
    }

    public List<AdminUserListResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(AdminUserListResponse::from)
                .toList();
    }

    public List<ProjectResponse> getUserProjects(Long userId) {
        return projectMemberRepository.findAllByUserId(userId).stream()
                .map(pm -> pm.getProject())
                .filter(p -> p.getStatus() != ProjectStatus.DELETED)
                .map(ProjectResponse::from)
                .toList();
    }

    private void addUserToDepartmentWorkspace(User user, Department department) {
        workspaceRepository.findByDepartmentIdAndDeletedFalse(department.getId())
                .ifPresent(workspace -> {
                    if (!workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspace.getId(), user.getId())) {
                        WorkspaceMember member = WorkspaceMember.builder()
                                .workspace(workspace)
                                .user(user)
                                .role(WorkspaceRole.MEMBER)
                                .build();
                        workspaceMemberRepository.save(member);
                    }
                });
    }
}
