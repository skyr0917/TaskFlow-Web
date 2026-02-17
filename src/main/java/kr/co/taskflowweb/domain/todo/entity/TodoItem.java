package kr.co.taskflowweb.domain.todo.entity;

import jakarta.persistence.*;
import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.global.common.BaseEntity;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "todo_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TodoItem extends BaseEntity {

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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TodoStatus status;

    private Integer sortOrder;

    @Builder
    public TodoItem(User user, Project project, String title, String description, Integer sortOrder) {
        this.user = user;
        this.project = project;
        this.title = title;
        this.description = description;
        this.status = TodoStatus.WAITING;
        this.sortOrder = sortOrder != null ? sortOrder : 0;
    }

    public void update(String title, String description) {
        if (title != null) this.title = title;
        if (description != null) this.description = description;
    }

    public void updateStatus(TodoStatus status) {
        this.status = status;
    }

    public void updateSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
