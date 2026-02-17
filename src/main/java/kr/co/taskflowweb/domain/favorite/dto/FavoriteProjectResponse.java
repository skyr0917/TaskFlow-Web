package kr.co.taskflowweb.domain.favorite.dto;

import kr.co.taskflowweb.domain.favorite.entity.UserFavoriteProject;

public record FavoriteProjectResponse(
        Long id,
        Long projectId,
        String projectName,
        String projectType,
        Integer sortOrder
) {
    public static FavoriteProjectResponse from(UserFavoriteProject favorite) {
        return new FavoriteProjectResponse(
                favorite.getId(),
                favorite.getProject().getId(),
                favorite.getProject().getName(),
                favorite.getProject().getProjectType().name(),
                favorite.getSortOrder()
        );
    }
}
