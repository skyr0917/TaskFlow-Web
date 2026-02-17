package kr.co.taskflowweb.domain.user.dto;

import kr.co.taskflowweb.domain.user.entity.User;

import java.time.LocalDateTime;

public record AdminUserListResponse(
        Long id,
        String email,
        String name,
        String departmentName,
        String role,
        String status,
        LocalDateTime createdAt
) {
    public static AdminUserListResponse from(User user) {
        return new AdminUserListResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getDepartment() != null ? user.getDepartment().getName() : null,
                user.getRole().name(),
                user.getStatus().name(),
                user.getCreatedAt()
        );
    }
}
