package com.workflowplatform.core.user.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequest {
    private String email;
    private String displayName;
    private List<String> initialRoles;
    private String password;
}
