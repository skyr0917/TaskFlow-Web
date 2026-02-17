package kr.co.taskflowweb.domain.todo.dto;

import jakarta.validation.constraints.Size;

public record TodoUpdateRequest(
        @Size(max = 200) String title,
        @Size(max = 1000) String description
) {}
