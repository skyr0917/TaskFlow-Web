package kr.co.taskflowweb.domain.todo.dto;

import kr.co.taskflowweb.domain.todo.entity.TodoItem;

import java.time.LocalDateTime;

public record TodoResponse(
        Long id,
        String title,
        String description,
        String status,
        Integer sortOrder,
        Long projectId,
        LocalDateTime createdAt
) {
    public static TodoResponse from(TodoItem todoItem) {
        return new TodoResponse(
                todoItem.getId(),
                todoItem.getTitle(),
                todoItem.getDescription(),
                todoItem.getStatus().name(),
                todoItem.getSortOrder(),
                todoItem.getProject().getId(),
                todoItem.getCreatedAt()
        );
    }
}
