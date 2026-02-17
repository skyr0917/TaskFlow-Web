package kr.co.taskflowweb.domain.schedule.dto;

import kr.co.taskflowweb.domain.schedule.entity.Schedule;

import java.time.LocalDateTime;

public record ScheduleResponse(
        Long id,
        String title,
        String description,
        LocalDateTime startTime,
        LocalDateTime endTime,
        boolean allDay,
        Integer notifyBefore,
        boolean notified,
        Long projectId,
        LocalDateTime createdAt
) {
    public static ScheduleResponse from(Schedule schedule) {
        return new ScheduleResponse(
                schedule.getId(),
                schedule.getTitle(),
                schedule.getDescription(),
                schedule.getStartTime(),
                schedule.getEndTime(),
                schedule.isAllDay(),
                schedule.getNotifyBefore(),
                schedule.isNotified(),
                schedule.getProject().getId(),
                schedule.getCreatedAt()
        );
    }
}
