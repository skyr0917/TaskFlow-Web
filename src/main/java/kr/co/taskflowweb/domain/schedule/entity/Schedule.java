package kr.co.taskflowweb.domain.schedule.entity;

import jakarta.persistence.*;
import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.global.common.BaseEntity;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "schedules")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Schedule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    private boolean allDay;

    private Integer notifyBefore;

    private boolean notified;

    @Builder
    public Schedule(User user, Project project, String title, String description,
                    LocalDateTime startTime, LocalDateTime endTime, boolean allDay,
                    Integer notifyBefore) {
        this.user = user;
        this.project = project;
        this.title = title;
        this.description = description;
        this.startTime = startTime;
        this.endTime = endTime;
        this.allDay = allDay;
        this.notifyBefore = notifyBefore;
        this.notified = false;
    }

    public void update(String title, String description, LocalDateTime startTime,
                       LocalDateTime endTime, boolean allDay, Integer notifyBefore) {
        if (title != null) this.title = title;
        if (description != null) this.description = description;
        if (startTime != null) this.startTime = startTime;
        if (endTime != null) this.endTime = endTime;
        this.allDay = allDay;
        this.notifyBefore = notifyBefore;
        this.notified = false;
    }

    public void markNotified() {
        this.notified = true;
    }
}
