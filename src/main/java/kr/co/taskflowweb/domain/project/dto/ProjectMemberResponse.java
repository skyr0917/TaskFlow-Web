package kr.co.taskflowweb.domain.project.dto;

import kr.co.taskflowweb.domain.project.entity.ProjectMember;

import java.time.LocalDateTime;

public record ProjectMemberResponse(
        Long id,
        Long userId,
        String userName,
        String userEmail,
        String role,
        LocalDateTime createdAt
) {
    public static ProjectMemberResponse from(ProjectMember member) {
        return new ProjectMemberResponse(
                member.getId(),
                member.getUser().getId(),
                member.getUser().getName(),
                member.getUser().getEmail(),
                member.getRole().name(),
                member.getCreatedAt()
        );
    }
}
