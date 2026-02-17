package kr.co.taskflowweb.domain.project.service;

import kr.co.taskflowweb.domain.department.entity.Department;
import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.project.entity.ProjectMember;
import kr.co.taskflowweb.domain.project.entity.ProjectRole;
import kr.co.taskflowweb.domain.project.entity.ProjectType;
import kr.co.taskflowweb.domain.project.repository.ProjectMemberRepository;
import kr.co.taskflowweb.domain.project.repository.ProjectRepository;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.domain.workspace.entity.Workspace;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProjectTemplateService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public void createDepartmentProjects(Workspace workspace, Department department, User admin) {
        createProject(workspace, department.getName() + " 일일보고", "일일 업무 보고를 작성합니다.", ProjectType.DAILY_REPORT, admin);
        createProject(workspace, department.getName() + " 주간보고", "주간 업무 보고를 작성합니다.", ProjectType.WEEKLY_REPORT, admin);
        createProject(workspace, department.getName() + " 월간보고", "월간 업무 보고를 작성합니다.", ProjectType.MONTHLY_REPORT, admin);
    }

    public void createUserPersonalProjects(User user, Workspace workspace) {
        createProject(workspace, "일정관리", "개인 일정을 관리합니다.", ProjectType.SCHEDULE, user);
        createProject(workspace, "TODO", "할 일 목록을 관리합니다.", ProjectType.TODO, user);
    }

    private void createProject(Workspace workspace, String name, String description, ProjectType type, User owner) {
        Project project = Project.builder()
                .name(name)
                .description(description)
                .workspace(workspace)
                .projectType(type)
                .build();
        projectRepository.save(project);

        ProjectMember member = ProjectMember.builder()
                .project(project)
                .user(owner)
                .role(ProjectRole.ADMIN)
                .build();
        projectMemberRepository.save(member);
    }
}
