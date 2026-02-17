package kr.co.taskflowweb.domain.favorite.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.domain.favorite.dto.FavoriteAddRequest;
import kr.co.taskflowweb.domain.favorite.dto.FavoriteProjectResponse;
import kr.co.taskflowweb.domain.favorite.dto.FavoriteReorderRequest;
import kr.co.taskflowweb.domain.favorite.service.FavoriteProjectService;
import kr.co.taskflowweb.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/favorites")
@RequiredArgsConstructor
public class FavoriteProjectController {

    private final FavoriteProjectService favoriteProjectService;

    @PostMapping
    public ApiResponse<FavoriteProjectResponse> addFavorite(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody FavoriteAddRequest request) {
        return ApiResponse.ok(favoriteProjectService.addFavorite(userDetails.getUsername(), request));
    }

    @GetMapping
    public ApiResponse<List<FavoriteProjectResponse>> getMyFavorites(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ApiResponse.ok(favoriteProjectService.getMyFavorites(userDetails.getUsername()));
    }

    @DeleteMapping("/{projectId}")
    public ApiResponse<Void> removeFavorite(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long projectId) {
        favoriteProjectService.removeFavorite(userDetails.getUsername(), projectId);
        return ApiResponse.ok();
    }

    @PutMapping("/reorder")
    public ApiResponse<Void> reorder(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody FavoriteReorderRequest request) {
        favoriteProjectService.reorder(userDetails.getUsername(), request);
        return ApiResponse.ok();
    }
}
