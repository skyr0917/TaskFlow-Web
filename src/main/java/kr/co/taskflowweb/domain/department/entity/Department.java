package kr.co.taskflowweb.domain.department.entity;

import jakarta.persistence.*;
import kr.co.taskflowweb.global.common.BaseEntity;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "departments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Department extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 7)
    private String color;

    private boolean deleted;

    @Builder
    public Department(String name, String color) {
        this.name = name;
        this.color = color;
        this.deleted = false;
    }

    public void update(String name, String color) {
        if (name != null) this.name = name;
        if (color != null) this.color = color;
    }

    public void softDelete() {
        this.deleted = true;
    }
}
