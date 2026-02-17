package kr.co.taskflowweb.web.controller;

import kr.co.taskflowweb.domain.favorite.service.FavoriteProjectService;
import kr.co.taskflowweb.domain.project.dto.ProjectResponse;
import kr.co.taskflowweb.domain.project.repository.ProjectMemberRepository;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import kr.co.taskflowweb.domain.schedule.service.ScheduleService;
import kr.co.taskflowweb.global.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Controller
@RequiredArgsConstructor
public class DashboardWebController {

    private final ProjectMemberRepository projectMemberRepository;
    private final FavoriteProjectService favoriteProjectService;
    private final ScheduleService scheduleService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("currentUser", user);
        model.addAttribute("currentPage", "dashboard");

        var projects = projectMemberRepository.findAllByUserId(user.getId()).stream()
                .map(pm -> pm.getProject())
                .filter(p -> p.getStatus() != ProjectStatus.DELETED)
                .map(ProjectResponse::from)
                .toList();
        model.addAttribute("projects", projects);

        var favorites = favoriteProjectService.getMyFavorites(user.getUsername());
        model.addAttribute("favorites", favorites);

        var favoriteProjectIds = favorites.stream()
                .map(f -> f.projectId())
                .toList();
        model.addAttribute("favoriteProjectIds", favoriteProjectIds);

        LocalDateTime todayStart = LocalDateTime.now().with(LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.now().with(LocalTime.MAX);
        var todaySchedules = scheduleService.getByDateRange(user.getUsername(), todayStart, todayEnd);
        model.addAttribute("todaySchedules", todaySchedules);

        return "dashboard";
    }

    @GetMapping("/settings")
    public String settings(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("currentUser", user);
        model.addAttribute("currentPage", "settings");
        return "settings";
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }
}
