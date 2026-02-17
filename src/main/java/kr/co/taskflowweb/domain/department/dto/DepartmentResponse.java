package kr.co.taskflowweb.domain.department.dto;

import kr.co.taskflowweb.domain.department.entity.Department;

import java.time.LocalDateTime;

public record DepartmentResponse(
        Long id,
        String name,
        String color,
        LocalDateTime createdAt
) {
    public static DepartmentResponse from(Department department) {
        return new DepartmentResponse(
                department.getId(),
                department.getName(),
                department.getColor(),
                department.getCreatedAt()
        );
    }
}
