package kr.co.taskflowweb.domain.workspace.entity;

import jakarta.persistence.*;
import kr.co.taskflowweb.domain.department.entity.Department;
import kr.co.taskflowweb.global.common.BaseEntity;
import kr.co.taskflowweb.domain.user.entity.User;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workspaces")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Workspace extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    private boolean deleted;

    @Builder
    public Workspace(String name, String description, User owner, Department department) {
        this.name = name;
        this.description = description;
        this.owner = owner;
        this.department = department;
        this.deleted = false;
    }

    public void update(String name, String description) {
        if (name != null) this.name = name;
        if (description != null) this.description = description;
    }

    public void softDelete() {
        this.deleted = true;
    }
}
