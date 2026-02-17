package kr.co.taskflowweb.domain.workspace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import kr.co.taskflowweb.domain.workspace.entity.WorkspaceRole;

public record WorkspaceMemberInviteRequest(
        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        String email,

        @NotNull(message = "역할은 필수입니다.")
        WorkspaceRole role
) {}
