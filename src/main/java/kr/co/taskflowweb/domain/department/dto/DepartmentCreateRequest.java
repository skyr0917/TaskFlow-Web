package kr.co.taskflowweb.domain.department.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DepartmentCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 7) String color
) {}
