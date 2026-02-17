package kr.co.taskflowweb.domain.todo.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record TodoReorderRequest(
        @NotNull List<Long> todoIds
) {}
