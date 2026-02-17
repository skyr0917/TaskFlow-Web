package kr.co.taskflowweb.domain.favorite.service;

import kr.co.taskflowweb.domain.favorite.dto.FavoriteAddRequest;
import kr.co.taskflowweb.domain.favorite.dto.FavoriteProjectResponse;
import kr.co.taskflowweb.domain.favorite.dto.FavoriteReorderRequest;
import kr.co.taskflowweb.domain.favorite.entity.UserFavoriteProject;
import kr.co.taskflowweb.domain.favorite.repository.UserFavoriteProjectRepository;
import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import kr.co.taskflowweb.domain.project.repository.ProjectRepository;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.domain.user.repository.UserRepository;
import kr.co.taskflowweb.global.error.BusinessException;
import kr.co.taskflowweb.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FavoriteProjectService {

    private final UserFavoriteProjectRepository favoriteRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Transactional
    public FavoriteProjectResponse addFavorite(String email, FavoriteAddRequest request) {
        User user = getUserByEmail(email);
        Project project = getProject(request.projectId());

        if (favoriteRepository.existsByUserIdAndProjectId(user.getId(), project.getId())) {
            throw new BusinessException(ErrorCode.ALREADY_FAVORITED);
        }

        int maxOrder = favoriteRepository.findAllByUserIdOrderBySortOrder(user.getId())
                .stream().mapToInt(f -> f.getSortOrder() != null ? f.getSortOrder() : 0).max().orElse(0);

        UserFavoriteProject favorite = UserFavoriteProject.builder()
                .user(user)
                .project(project)
                .sortOrder(maxOrder + 1)
                .build();
        favoriteRepository.save(favorite);

        return FavoriteProjectResponse.from(favorite);
    }

    @Transactional
    public void removeFavorite(String email, Long projectId) {
        User user = getUserByEmail(email);
        if (!favoriteRepository.existsByUserIdAndProjectId(user.getId(), projectId)) {
            throw new BusinessException(ErrorCode.FAVORITE_NOT_FOUND);
        }
        favoriteRepository.deleteByUserIdAndProjectId(user.getId(), projectId);
    }

    public List<FavoriteProjectResponse> getMyFavorites(String email) {
        User user = getUserByEmail(email);
        return favoriteRepository.findAllByUserIdOrderBySortOrder(user.getId()).stream()
                .map(FavoriteProjectResponse::from)
                .toList();
    }

    @Transactional
    public void reorder(String email, FavoriteReorderRequest request) {
        User user = getUserByEmail(email);
        List<Long> projectIds = request.projectIds();
        for (int i = 0; i < projectIds.size(); i++) {
            UserFavoriteProject favorite = favoriteRepository.findByUserIdAndProjectId(user.getId(), projectIds.get(i))
                    .orElseThrow(() -> new BusinessException(ErrorCode.FAVORITE_NOT_FOUND));
            favorite.updateSortOrder(i);
        }
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private Project getProject(Long projectId) {
        return projectRepository.findByIdAndStatusNot(projectId, ProjectStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));
    }
}
