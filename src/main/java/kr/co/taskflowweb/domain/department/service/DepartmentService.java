package kr.co.taskflowweb.domain.department.service;

import kr.co.taskflowweb.domain.department.dto.DepartmentCreateRequest;
import kr.co.taskflowweb.domain.department.dto.DepartmentResponse;
import kr.co.taskflowweb.domain.department.dto.DepartmentUpdateRequest;
import kr.co.taskflowweb.domain.department.entity.Department;
import kr.co.taskflowweb.domain.department.repository.DepartmentRepository;
import kr.co.taskflowweb.domain.project.service.ProjectTemplateService;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;
    private final ProjectTemplateService projectTemplateService;

    @Transactional
    public DepartmentResponse create(String adminEmail, DepartmentCreateRequest request) {
        if (departmentRepository.existsByNameAndDeletedFalse(request.name())) {
            throw new BusinessException(ErrorCode.DUPLICATE_DEPARTMENT_NAME);
        }

        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        Department department = Department.builder()
                .name(request.name())
                .color(request.color())
                .build();
        departmentRepository.save(department);

        Workspace workspace = Workspace.builder()
                .name(request.name() + " 워크스페이스")
                .description(request.name() + " 부서 워크스페이스")
                .owner(admin)
                .department(department)
                .build();
        workspaceRepository.save(workspace);

        WorkspaceMember ownerMember = WorkspaceMember.builder()
                .workspace(workspace)
                .user(admin)
                .role(WorkspaceRole.ADMIN)
                .build();
        workspaceMemberRepository.save(ownerMember);

        projectTemplateService.createDepartmentProjects(workspace, department, admin);

        return DepartmentResponse.from(department);
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentUpdateRequest request) {
        Department department = departmentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));

        if (request.name() != null && !request.name().equals(department.getName())
                && departmentRepository.existsByNameAndDeletedFalse(request.name())) {
            throw new BusinessException(ErrorCode.DUPLICATE_DEPARTMENT_NAME);
        }

        department.update(request.name(), request.color());
        return DepartmentResponse.from(department);
    }

    @Transactional
    public void delete(Long id) {
        Department department = departmentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));
        department.softDelete();
    }

    public List<DepartmentResponse> getAll() {
        return departmentRepository.findAllByDeletedFalse().stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    public DepartmentResponse getById(Long id) {
        Department department = departmentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));
        return DepartmentResponse.from(department);
    }
}
