package kr.co.taskflowweb.domain.favorite.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record FavoriteReorderRequest(
        @NotNull List<Long> projectIds
) {}
