package kr.co.taskflowweb.domain.project.entity;

import jakarta.persistence.*;
import kr.co.taskflowweb.domain.workspace.entity.Workspace;
import kr.co.taskflowweb.global.common.BaseEntity;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "projects")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Project extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProjectStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProjectType projectType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workspace_id", nullable = false)
    private Workspace workspace;

    @Builder
    public Project(String name, String description, Workspace workspace, ProjectType projectType) {
        this.name = name;
        this.description = description;
        this.workspace = workspace;
        this.status = ProjectStatus.ACTIVE;
        this.projectType = projectType != null ? projectType : ProjectType.GENERAL;
    }

    public void update(String name, String description) {
        if (name != null) this.name = name;
        if (description != null) this.description = description;
    }

    public void archive() {
        this.status = ProjectStatus.ARCHIVED;
    }

    public void softDelete() {
        this.status = ProjectStatus.DELETED;
    }
}
