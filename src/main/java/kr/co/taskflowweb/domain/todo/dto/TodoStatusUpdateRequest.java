package kr.co.taskflowweb.domain.todo.dto;

import jakarta.validation.constraints.NotNull;
import kr.co.taskflowweb.domain.todo.entity.TodoStatus;

public record TodoStatusUpdateRequest(
        @NotNull TodoStatus status
) {}
