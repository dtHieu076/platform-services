package com.workflow_platform.core.user.dto;

import lombok.*;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRolesRequest {
    @NotEmpty(message = "Role IDs list must not be empty")
    private List<UUID> roleIds;
    private String reason;
}