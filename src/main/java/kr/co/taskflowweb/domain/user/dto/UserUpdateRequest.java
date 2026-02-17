package kr.co.taskflowweb.domain.user.dto;

import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @Size(max = 50, message = "이름은 50자 이하여야 합니다.")
        String name,

        String profileImage,

        String theme
) {}
