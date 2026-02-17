package kr.co.taskflowweb.domain.favorite.dto;

import jakarta.validation.constraints.NotNull;

public record FavoriteAddRequest(
        @NotNull Long projectId
) {}
