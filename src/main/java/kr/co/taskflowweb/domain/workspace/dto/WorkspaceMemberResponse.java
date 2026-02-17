package kr.co.taskflowweb.domain.workspace.dto;

import kr.co.taskflowweb.domain.workspace.entity.WorkspaceMember;

import java.time.LocalDateTime;

public record WorkspaceMemberResponse(
        Long id,
        Long userId,
        String userName,
        String userEmail,
        String role,
        LocalDateTime createdAt
) {
    public static WorkspaceMemberResponse from(WorkspaceMember member) {
        return new WorkspaceMemberResponse(
                member.getId(),
                member.getUser().getId(),
                member.getUser().getName(),
                member.getUser().getEmail(),
                member.getRole().name(),
                member.getCreatedAt()
        );
    }
}
