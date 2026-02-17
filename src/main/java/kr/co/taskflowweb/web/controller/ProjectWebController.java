package kr.co.taskflowweb.web.controller;

import kr.co.taskflowweb.domain.favorite.repository.UserFavoriteProjectRepository;
import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import kr.co.taskflowweb.domain.project.repository.ProjectRepository;
import kr.co.taskflowweb.domain.schedule.service.ScheduleService;
import kr.co.taskflowweb.domain.todo.service.TodoService;
import kr.co.taskflowweb.global.error.BusinessException;
import kr.co.taskflowweb.global.error.ErrorCode;
import kr.co.taskflowweb.global.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
@RequiredArgsConstructor
public class ProjectWebController {

    private final ProjectRepository projectRepository;
    private final TodoService todoService;
    private final ScheduleService scheduleService;
    private final UserFavoriteProjectRepository favoriteRepository;

    @GetMapping("/projects/{id}")
    public String projectDetail(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails user,
                                Model model) {
        Project project = projectRepository.findByIdAndStatusNot(id, ProjectStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        model.addAttribute("currentUser", user);
        model.addAttribute("currentPage", "project-detail");
        model.addAttribute("project", project);
        model.addAttribute("projectType", project.getProjectType().name());
        model.addAttribute("isFavorite",
                favoriteRepository.existsByUserIdAndProjectId(user.getId(), id));

        switch (project.getProjectType()) {
            case TODO -> model.addAttribute("todos", todoService.getByProject(id));
            case SCHEDULE -> model.addAttribute("schedules",
                    scheduleService.getByUser(user.getUsername()));
            default -> {}
        }

        return "project/detail";
    }
}
