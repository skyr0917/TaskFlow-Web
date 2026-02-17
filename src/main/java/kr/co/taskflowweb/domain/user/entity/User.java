package kr.co.taskflowweb.domain.user.entity;

import jakarta.persistence.*;
import kr.co.taskflowweb.domain.department.entity.Department;
import kr.co.taskflowweb.global.common.BaseEntity;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 50)
    private String name;

    private String profileImage;

    @Column(length = 20)
    private String theme;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Builder
    public User(String email, String password, String name, String profileImage, UserStatus status, UserRole role, Department department) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.profileImage = profileImage;
        this.theme = "aurora";
        this.status = status != null ? status : UserStatus.ACTIVE;
        this.role = role != null ? role : UserRole.USER;
        this.department = department;
    }

    public void updateProfile(String name, String profileImage, String theme) {
        if (name != null) this.name = name;
        if (profileImage != null) this.profileImage = profileImage;
        if (theme != null) this.theme = theme;
    }

    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }

    public void deactivate() {
        this.status = UserStatus.INACTIVE;
    }

    public void updateDepartment(Department department) {
        this.department = department;
    }
}
