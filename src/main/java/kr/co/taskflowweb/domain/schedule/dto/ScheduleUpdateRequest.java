package kr.co.taskflowweb.domain.schedule.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ScheduleUpdateRequest(
        @Size(max = 200) String title,
        @Size(max = 1000) String description,
        LocalDateTime startTime,
        LocalDateTime endTime,
        boolean allDay,
        Integer notifyBefore
) {}
