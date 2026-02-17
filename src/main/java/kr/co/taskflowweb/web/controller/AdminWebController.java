package kr.co.taskflowweb.web.controller;

import kr.co.taskflowweb.domain.department.service.DepartmentService;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import kr.co.taskflowweb.domain.project.repository.ProjectRepository;
import kr.co.taskflowweb.domain.user.repository.UserRepository;
import kr.co.taskflowweb.domain.department.repository.DepartmentRepository;
import kr.co.taskflowweb.domain.user.entity.UserStatus;
import kr.co.taskflowweb.global.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminWebController {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final ProjectRepository projectRepository;
    private final DepartmentService departmentService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("currentUser", user);
        model.addAttribute("currentPage", "admin-dashboard");
        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("totalDepartments", departmentRepository.findAllByDeletedFalse().size());
        model.addAttribute("totalProjects", projectRepository.findAll().stream()
                .filter(p -> p.getStatus() != ProjectStatus.DELETED).count());
        model.addAttribute("activeUsers", userRepository.findAll().stream()
                .filter(u -> u.getStatus() == UserStatus.ACTIVE).count());
        return "admin/dashboard";
    }

    @GetMapping("/departments")
    public String departments(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("currentUser", user);
        model.addAttribute("currentPage", "admin-departments");
        model.addAttribute("departments", departmentService.getAll());
        return "admin/departments";
    }

    @GetMapping("/users")
    public String users(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("currentUser", user);
        model.addAttribute("currentPage", "admin-users");
        model.addAttribute("departments", departmentService.getAll());
        return "admin/users";
    }

    @GetMapping("/projects")
    public String projects(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("currentUser", user);
        model.addAttribute("currentPage", "admin-projects");
        return "admin/projects";
    }
}
