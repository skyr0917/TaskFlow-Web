package kr.co.taskflowweb.domain.schedule.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ScheduleCreateRequest(
        @NotNull Long projectId,
        @NotBlank @Size(max = 200) String title,
        @Size(max = 1000) String description,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime,
        boolean allDay,
        Integer notifyBefore
) {}
