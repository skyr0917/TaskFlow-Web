package kr.co.taskflowweb.domain.favorite.entity;

import jakarta.persistence.*;
import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.global.common.BaseEntity;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_favorite_projects",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "project_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserFavoriteProject extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    private Integer sortOrder;

    @Builder
    public UserFavoriteProject(User user, Project project, Integer sortOrder) {
        this.user = user;
        this.project = project;
        this.sortOrder = sortOrder != null ? sortOrder : 0;
    }

    public void updateSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
