package com.yourplatform.core.user.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private UUID id;
    private String email;
    private String displayName;
    private List<String> roles;
    private List<UUID> teamScopeIds;
    private Boolean disabled;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
