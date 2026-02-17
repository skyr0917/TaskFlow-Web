package kr.co.taskflowweb.domain.project.dto;

import kr.co.taskflowweb.domain.project.entity.Project;

import java.time.LocalDateTime;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        String status,
        String projectType,
        Long workspaceId,
        LocalDateTime createdAt
) {
    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus().name(),
                project.getProjectType().name(),
                project.getWorkspace().getId(),
                project.getCreatedAt()
        );
    }
}
