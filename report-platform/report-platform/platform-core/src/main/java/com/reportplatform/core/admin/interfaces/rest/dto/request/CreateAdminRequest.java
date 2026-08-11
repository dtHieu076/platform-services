package com.reportplatform.core.admin.interfaces.rest.dto.request;

import com.reportplatform.core.admin.domain.model.AdminRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateAdminRequest(
        @NotBlank @Pattern(regexp = "^[a-z0-9._-]{3,32}$")
        String username,
        @NotBlank @Size(max = 255)
        String displayName,
        @NotBlank @Size(min = 8, max = 128)
        String rawPassword,
        @NotNull AdminRole role,
        UUID tenantId
) {}
