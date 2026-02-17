package kr.co.taskflowweb.domain.user.dto;

import kr.co.taskflowweb.domain.user.entity.User;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String email,
        String name,
        String profileImage,
        String status,
        String role,
        String theme,
        LocalDateTime createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getProfileImage(),
                user.getStatus().name(),
                user.getRole().name(),
                user.getTheme() != null ? user.getTheme() : "aurora",
                user.getCreatedAt()
        );
    }
}
