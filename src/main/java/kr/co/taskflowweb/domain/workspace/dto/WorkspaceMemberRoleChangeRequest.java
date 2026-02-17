package kr.co.taskflowweb.domain.workspace.dto;

import jakarta.validation.constraints.NotNull;
import kr.co.taskflowweb.domain.workspace.entity.WorkspaceRole;

public record WorkspaceMemberRoleChangeRequest(
        @NotNull(message = "역할은 필수입니다.")
        WorkspaceRole role
) {}
